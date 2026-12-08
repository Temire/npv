package org.pario.npv.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Proves a versioned stamp keyring really arrives from a provider-written
 * config-tree directory, and not just from a YAML file in a test.
 *
 * <p>This matters because a keyring is a <em>map</em> of properties, not a single
 * one, and the whole rotation design depends on a provider being able to deliver
 * one. A live run against the real service showed that assumption cannot be
 * taken on trust, so it is pinned here: these tests fail if the directory shape
 * the materializer writes stops binding.
 */
class CertificateStampKeysBindingTest {

  @Configuration
  @EnableConfigurationProperties(CertificateStampKeys.class)
  static class MinimalConfig {
    // Nothing else: this is about how configuration binds, not the service's beans.
  }

  private ConfigurableApplicationContext run(Path secretsDir) {
    SpringApplication application = new SpringApplication(MinimalConfig.class);
    application.setWebApplicationType(WebApplicationType.NONE);
    return application.run("--spring.config.import=optional:configtree:" + secretsDir + "/");
  }

  private void write(Path directory, String property, String value) throws Exception {
    Path file = directory.resolve(property);
    Files.createDirectories(file.getParent());
    Files.write(file, value.getBytes(StandardCharsets.UTF_8));
  }

  @Test void bindsAKeyringWrittenAsOneFilePerKey(@TempDir Path dir) throws Exception {
    // Exactly the shape infra/secrets/materialize.ps1 writes: the Spring property
    // name is the file name.
    write(dir, "certificate.signing-keys.v1", "first-stamp-key");
    write(dir, "certificate.signing-keys.v2", "second-stamp-key");
    write(dir, "certificate.active-signing-key-id", "v2");

    try (ConfigurableApplicationContext context = run(dir)) {
      CertificateStampKeys keys = context.getBean(CertificateStampKeys.class);

      assertEquals("v2", keys.activeKeyId(), "new certificates must be stamped with the active key");
      assertEquals("second-stamp-key", keys.keyFor("v2"));
      assertEquals("first-stamp-key", keys.keyFor("v1"),
          "the retired key must still be available, or certificates it stamped stop verifying");
      assertNull(keys.keyFor("v3"));
    }
  }

  @Test void bindsAKeyringWrittenAsADirectoryPerProperty(@TempDir Path dir) throws Exception {
    // The other shape a provider may produce - Vault/OpenBao Agent templates and
    // Kubernetes secret mounts both tend to nest - where the directory is the
    // property prefix and each file inside is one key.
    write(dir, "certificate/signing-keys/v1", "first-stamp-key");
    write(dir, "certificate/signing-keys/v2", "second-stamp-key");
    write(dir, "certificate/active-signing-key-id", "v2");

    try (ConfigurableApplicationContext context = run(dir)) {
      CertificateStampKeys keys = context.getBean(CertificateStampKeys.class);

      assertEquals("v2", keys.activeKeyId());
      assertEquals("second-stamp-key", keys.keyFor("v2"));
      assertEquals("first-stamp-key", keys.keyFor("v1"));
    }
  }

  @Test void withOnlyTheSingleLegacyKeyNothingChangesFromTodaysBehaviour(@TempDir Path dir) throws Exception {
    write(dir, "certificate.signing-key", "only-key");

    try (ConfigurableApplicationContext context = run(dir)) {
      CertificateStampKeys keys = context.getBean(CertificateStampKeys.class);

      assertEquals("v1", keys.activeKeyId(), "the legacy id is the default active id");
      assertEquals("only-key", keys.keyFor(null), "a certificate with no recorded key id");
      assertEquals("only-key", keys.keyFor("v1"));
    }
  }
}
