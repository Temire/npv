package org.pario.cdn.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.env.MockEnvironment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Proves a materialized secret can be replaced while this service keeps running,
 * which is the whole point of {@link ReloadableSecrets}, and proves the two
 * properties that stop a rotation becoming an incident: a reload is
 * all-or-nothing, and the replaced value stays acceptable for a grace window.
 *
 * <p>Nothing here is provider-specific. The directory these tests write is
 * exactly what any provider's materializer produces - one file per Spring
 * property, holding only the value - so these tests hold for OpenBao, Vault, a
 * Kubernetes secret mount, SOPS or a plain file drop alike.
 */
class ReloadableSecretsTest {

  private static final String PROPERTY = "app.cdn.link-signing-secret";
  private static final String FIRST = "first-signing-key-at-least-32-characters";
  private static final String SECOND = "second-signing-key-at-least-32-characters";

  /** Builds a holder started on {@code startsOn}, re-reading {@code directory}. */
  private ReloadableSecrets holder(Path directory, String startsOn, long graceSeconds) {
    return new ReloadableSecrets(
        new MockEnvironment().withProperty(PROPERTY, startsOn),
        directory == null ? "" : directory.toString(), graceSeconds);
  }

  private void write(Path directory, String value) throws Exception {
    Files.write(directory.resolve(PROPERTY), value.getBytes(StandardCharsets.UTF_8));
  }

  @Test void swapsInTheNewValueAndKeepsTheRetiredOneAcceptableForTheGraceWindow(@TempDir Path dir)
      throws Exception {
    write(dir, FIRST);
    ReloadableSecrets secrets = holder(dir, FIRST, 600);
    assertEquals(FIRST, secrets.current(PROPERTY));

    // The provider rotates: it rewrites the directory of a running service.
    write(dir, SECOND);
    ReloadableSecrets.Result result = secrets.reload();

    assertTrue(result.applied());
    assertEquals("reloaded", result.status());
    assertEquals("rotated", result.properties().get(PROPERTY));
    assertEquals(SECOND, secrets.current(PROPERTY), "new work must be signed with the new secret");
    assertEquals(List.of(SECOND, FIRST), secrets.accepted(PROPERTY),
        "links already issued were signed with the retired secret and must still verify");
    assertNotNull(secrets.lastReloadAt());
  }

  @Test void stopsAcceptingTheRetiredValueOnceTheGraceWindowHasPassed(@TempDir Path dir) throws Exception {
    write(dir, FIRST);
    // Grace zero is the window having already elapsed, without a test that waits.
    ReloadableSecrets secrets = holder(dir, FIRST, 0);

    write(dir, SECOND);
    assertTrue(secrets.reload().applied());

    assertEquals(List.of(SECOND), secrets.accepted(PROPERTY),
        "past the window the old secret must be refused, or rotation never actually retires it");
  }

  @Test void aDirectoryMissingAPropertyIsANoOpRatherThanAHalfRotation(@TempDir Path dir) throws Exception {
    ReloadableSecrets secrets = holder(dir, FIRST, 600);

    ReloadableSecrets.Result result = secrets.reload();

    assertFalse(result.applied());
    assertEquals("rejected", result.status());
    assertTrue(result.properties().isEmpty());
    assertEquals(FIRST, secrets.current(PROPERTY), "the service must stay on its working value");
    assertTrue(result.detail().contains(PROPERTY), "an operator needs to know which property was at fault");
  }

  @Test void anEmptyValueIsRejectedAndChangesNothing(@TempDir Path dir) throws Exception {
    write(dir, FIRST);
    ReloadableSecrets secrets = holder(dir, FIRST, 600);

    // A provider that fails mid-write, or writes a placeholder, must not be able
    // to blank the signing secret of a running service.
    write(dir, "");
    ReloadableSecrets.Result result = secrets.reload();

    assertFalse(result.applied());
    assertEquals("rejected", result.status());
    assertEquals(FIRST, secrets.current(PROPERTY));
    assertEquals(List.of(FIRST), secrets.accepted(PROPERTY));
  }

  @Test void anUnchangedDirectoryKeepsTheValueAndDoesNotRetireIt(@TempDir Path dir) throws Exception {
    write(dir, FIRST);
    ReloadableSecrets secrets = holder(dir, FIRST, 600);

    ReloadableSecrets.Result result = secrets.reload();

    assertTrue(result.applied());
    assertEquals("unchanged", result.status());
    assertEquals("unchanged", result.properties().get(PROPERTY));
    assertEquals(List.of(FIRST), secrets.accepted(PROPERTY),
        "a reload that changed nothing must not leave a phantom retired key accepted");
  }

  @Test void reportsNotConfiguredWithNoProviderDirectory() {
    ReloadableSecrets secrets = holder(null, FIRST, 600);

    ReloadableSecrets.Result result = secrets.reload();

    assertFalse(result.applied());
    assertEquals("not-configured", result.status());
    assertEquals(FIRST, secrets.current(PROPERTY), "with no provider the start-up value stands");
  }

  @Test void reportsUnavailableWhenTheDirectoryIsNotThere(@TempDir Path dir) {
    ReloadableSecrets secrets = holder(dir.resolve("never-materialized"), FIRST, 600);

    ReloadableSecrets.Result result = secrets.reload();

    assertFalse(result.applied());
    assertEquals("unavailable", result.status());
    assertEquals(FIRST, secrets.current(PROPERTY));
  }

  @Test void trimsExactlyOneTrailingNewlineJustAsSpringsConfigTreeDoes(@TempDir Path dir) throws Exception {
    // Spring trims one trailing newline when it reads a config-tree file at
    // start-up. If a reload did not, the same file would yield a value one byte
    // different from the one the service started with, and every signature made
    // with it would be wrong - a rotation that silently breaks verification.
    ReloadableSecrets secrets = holder(dir, FIRST, 600);
    write(dir, SECOND + "\n");

    assertTrue(secrets.reload().applied());
    assertEquals(SECOND, secrets.current(PROPERTY));

    write(dir, SECOND + "\n\n");
    assertTrue(secrets.reload().applied());
    assertEquals(SECOND + "\n", secrets.current(PROPERTY), "only one newline is the file's own terminator");
  }

  @Test void neverPutsASecretValueInItsResult(@TempDir Path dir) throws Exception {
    write(dir, FIRST);
    ReloadableSecrets secrets = holder(dir, FIRST, 600);
    write(dir, SECOND);

    // Includes no digest either: a hash of a secret still lets a guess be
    // confirmed offline.
    String rendered = secrets.reload().toString();
    assertFalse(rendered.contains(FIRST), "the retired value must not appear in the reload result");
    assertFalse(rendered.contains(SECOND), "the new value must not appear in the reload result");
    assertTrue(rendered.contains(PROPERTY), "property names are what an operator needs");
  }

  @Test void refusesToReloadAPropertyItDoesNotDeclare(@TempDir Path dir) {
    ReloadableSecrets secrets = holder(dir, FIRST, 600);

    // Reading an undeclared property through the holder is a programming error,
    // and must fail loudly rather than quietly return null and sign with it.
    assertThrows(IllegalArgumentException.class, () -> secrets.current("security.jwt.secret-key"));
  }
}
