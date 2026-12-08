package org.pario.cdn.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Lets a materialized secret change while this service keeps running.
 *
 * <p><b>Why this class exists at all.</b> Secrets arrive as ordinary Spring
 * properties from a config-tree directory (see infra/secrets/README.md). Spring
 * reads that directory once, while the context is being built, and every
 * {@code @Value}-injected field captures its value at injection time. So
 * re-running the provider's materializer against a running service changes the
 * files on disk and nothing else: the service goes on using the value it started
 * with until it is restarted.
 *
 * <p>Spring Cloud solves this with {@code /actuator/refresh} and
 * {@code @RefreshScope}. That is deliberately not available here - the Spring
 * Cloud Vault client was removed precisely because it is provider lock-in, and
 * with it went the refresh endpoint. This is the core-Spring replacement for the
 * one piece of it that is actually needed, and it costs no dependency.
 *
 * <p><b>The mechanism.</b> A secret that must survive rotation is read through
 * this holder at the moment it is used, rather than captured once. Reloading
 * then means re-reading the directory and swapping an atomic reference; no bean
 * is re-created and no proxy is involved, which is what makes this small enough
 * to be obviously correct.
 *
 * <p><b>Two properties worth stating, because they are the ones that prevent an
 * incident:</b>
 *
 * <ul>
 *   <li><b>A reload is all-or-nothing.</b> Every declared property is read and
 *       validated before any of them is applied. A provider that writes a
 *       partial or empty directory therefore leaves this service on its previous
 *       working values instead of half-rotated. (The materializer also refuses to
 *       write partially; this does not trust it to.)
 *   <li><b>The replaced value stays acceptable for a grace window.</b> Signed
 *       artefacts already in flight were signed with the old secret. Dropping it
 *       the instant a new one arrives would invalidate every live signature, so
 *       {@link #accepted} returns the previous value too until the window
 *       expires. The window must be at least as long as the lifetime of whatever
 *       the secret signs.
 * </ul>
 *
 * <p>No value is logged, returned by the reload endpoint, or exposed in any form.
 */
@Component
public class ReloadableSecrets {

  /**
   * The properties this service is willing to change without a restart.
   *
   * <p>Only the link-signing secret. It is the safest of the project's four
   * signing keys to rotate because a signed link lives at most 600 seconds, so
   * the grace window below fully covers everything already issued. The JWT key,
   * the OTP pepper and the certificate stamping key are deliberately absent:
   * rotating those needs key versioning rather than a grace window, which is
   * separate design work.
   */
  private static final List<String> RELOADABLE = List.of("app.cdn.link-signing-secret");

  private final Path directory;
  private final Duration grace;
  private final Map<String, AtomicReference<Versioned>> values = new LinkedHashMap<>();
  private volatile Instant lastReloadAt;

  /** A secret, the one it replaced, and when the swap happened. */
  private record Versioned(String current, String previous, Instant rotatedAt) {}

  // Explicit, because this class also has a private constructor for the static
  // factory below. Spring only auto-selects when there is exactly one candidate;
  // with two it falls back to looking for a no-argument constructor, finds none,
  // and the service fails to start.
  @Autowired
  public ReloadableSecrets(Environment environment,
      @Value("${app.secrets.dir:}") String secretsDirectory,
      @Value("${app.secrets.reload-grace-seconds:600}") long graceSeconds) {
    // Seeded from the Environment, so the starting value is whatever the service
    // would have used anyway: the materialized secret if a provider wrote one,
    // otherwise the application.yml fallback. Start-up behaviour is therefore
    // completely unchanged by introducing this class.
    this(startupValues(environment), secretsDirectory.isBlank() ? null : secretsDirectory, graceSeconds);
  }

  private ReloadableSecrets(Map<String, String> startupValues, String secretsDirectory, long graceSeconds) {
    this.directory = secretsDirectory == null
        ? null
        : Paths.get(secretsDirectory).toAbsolutePath().normalize();
    this.grace = Duration.ofSeconds(Math.max(0, graceSeconds));
    startupValues.forEach((property, value) ->
        values.put(property, new AtomicReference<>(new Versioned(value, null, null))));
  }

  private static Map<String, String> startupValues(Environment environment) {
    Map<String, String> startup = new LinkedHashMap<>();
    for (String property : RELOADABLE) {
      startup.put(property, environment.getProperty(property, ""));
    }
    return startup;
  }

  /**
   * A holder with fixed values and no provider directory, for unit tests of the
   * components that read a secret through it. {@link #reload()} on one of these
   * reports "not-configured" and changes nothing, which is the truthful answer
   * for a holder that was never pointed at a provider.
   */
  public static ReloadableSecrets fixed(Map<String, String> startupValues) {
    return new ReloadableSecrets(startupValues, null, 600);
  }

  /** The value in force now. Call this at the point of use, never cache it. */
  public String current(String property) {
    return reference(property).get().current();
  }

  /**
   * Every value a signature may legitimately have been made with: the current
   * secret, plus the one it replaced while still inside the grace window.
   *
   * <p>Verification sides must use this. Signing sides must use
   * {@link #current}, so that nothing new is ever signed with a retired secret.
   */
  public List<String> accepted(String property) {
    Versioned versioned = reference(property).get();
    List<String> accepted = new ArrayList<>(2);
    accepted.add(versioned.current());
    if (versioned.previous() != null && versioned.rotatedAt() != null
        && Instant.now().isBefore(versioned.rotatedAt().plus(grace))) {
      accepted.add(versioned.previous());
    }
    return accepted;
  }

  /** Properties this service can reload, for the endpoint's report. */
  public List<String> reloadableProperties() {
    return Collections.unmodifiableList(new ArrayList<>(values.keySet()));
  }

  public Instant lastReloadAt() {
    return lastReloadAt;
  }

  public Duration graceWindow() {
    return grace;
  }

  /**
   * Re-reads the config-tree directory and swaps in anything that changed.
   *
   * <p>Synchronized so two concurrent reloads cannot interleave and lose a
   * previous value that is still inside its grace window.
   */
  public synchronized Result reload() {
    if (directory == null) {
      return new Result(false, "not-configured",
          "app.secrets.dir is not set, so there is no provider directory to re-read", Map.of(), Instant.now());
    }
    if (!Files.isDirectory(directory)) {
      return new Result(false, "unavailable",
          "no secrets directory is present; the provider has not materialized one", Map.of(), Instant.now());
    }

    // Read and validate the whole set before touching anything. This is the
    // all-or-nothing guarantee: a bad directory must be a no-op, not a partial
    // rotation that breaks signing until someone notices.
    Map<String, String> fresh = new LinkedHashMap<>();
    for (String property : values.keySet()) {
      Path file = directory.resolve(property);
      if (!Files.isRegularFile(file)) {
        return rejected(property, "is not present in the secrets directory");
      }
      String value;
      try {
        value = trimOneTrailingNewline(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
      } catch (IOException exception) {
        return rejected(property, "could not be read");
      }
      if (value.isEmpty()) {
        return rejected(property, "is empty");
      }
      fresh.put(property, value);
    }

    Instant at = Instant.now();
    Map<String, String> report = new LinkedHashMap<>();
    boolean anyChange = false;
    for (Map.Entry<String, String> entry : fresh.entrySet()) {
      AtomicReference<Versioned> reference = values.get(entry.getKey());
      Versioned existing = reference.get();
      if (existing.current().equals(entry.getValue())) {
        report.put(entry.getKey(), "unchanged");
        continue;
      }
      reference.set(new Versioned(entry.getValue(), existing.current(), at));
      report.put(entry.getKey(), "rotated");
      anyChange = true;
    }
    this.lastReloadAt = at;
    return new Result(true, anyChange ? "reloaded" : "unchanged", null, report, at);
  }

  private Result rejected(String property, String why) {
    // Names the property, never the value, and changes nothing.
    return new Result(false, "rejected", property + " " + why
        + "; no secret was changed", Map.of(), Instant.now());
  }

  private AtomicReference<Versioned> reference(String property) {
    AtomicReference<Versioned> reference = values.get(property);
    if (reference == null) {
      throw new IllegalArgumentException(property + " is not declared reloadable in ReloadableSecrets");
    }
    return reference;
  }

  /**
   * Matches Spring's own config-tree handling, which trims a single trailing
   * newline. Without this, a reloaded value could differ from the value the same
   * file produced at start-up purely by one byte, and every signature made with
   * it would be wrong.
   */
  private static String trimOneTrailingNewline(String value) {
    if (value.endsWith("\r\n")) return value.substring(0, value.length() - 2);
    if (value.endsWith("\n")) return value.substring(0, value.length() - 1);
    return value;
  }

  /**
   * The outcome of a reload. Carries property names and whether each changed.
   * It carries no secret value, and no fingerprint of one either: a digest of a
   * secret still lets a guess be confirmed offline.
   */
  public record Result(boolean applied, String status, String detail,
      Map<String, String> properties, Instant at) {}
}
