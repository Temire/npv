package org.pario.cdn.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guards the provider-agnostic secrets contract.
 *
 * <p>Secrets reach this service as ordinary Spring properties from a directory of
 * files, one file per property, via the {@code configtree} import in
 * application.yml. Which secrets manager wrote that directory is deliberately
 * unknowable from here: OpenBao, Vault, AWS Secrets Manager, a Kubernetes secret
 * mount, SOPS or a plain environment variable all look the same to the service.
 * See infra/secrets/README.md.
 *
 * <p>These tests exist because that property is easy to lose by accident. Anyone
 * who re-introduces a secrets-manager client library, or drops the import, breaks
 * one of them.
 */
class SecretsConfigTreeTest {

  @Configuration
  static class MinimalConfig {
    // Nothing is scanned on purpose. These tests are about how configuration is
    // assembled, not about the service's beans.
  }

  private ConfigurableApplicationContext run(String secretsDir) {
    SpringApplication application = new SpringApplication(MinimalConfig.class);
    application.setWebApplicationType(WebApplicationType.NONE);
    // The placeholder in application.yml is ${NPV_SECRETS_DIR:...}; a property of
    // that name resolves it, which is also how the environment variable does.
    return application.run("--NPV_SECRETS_DIR=" + secretsDir);
  }

  @Test void readsSecretFromAMaterializedDirectoryAndPrefersItOverTheFallback(@TempDir Path dir) throws Exception {
    // Exactly what infra/secrets/materialize.ps1 writes, for any provider:
    // a file named after the Spring property, holding only the value.
    Files.write(dir.resolve("app.cdn.link-signing-secret"),
        "materialized-secret-not-a-real-key".getBytes(StandardCharsets.UTF_8));

    try (ConfigurableApplicationContext context = run(dir.toString())) {
      assertEquals("materialized-secret-not-a-real-key",
          context.getEnvironment().getProperty("app.cdn.link-signing-secret"),
          "the materialized value must win over the ${CDN_LINK_SIGNING_SECRET:} fallback in application.yml");
    }
  }

  @Test void startsWithNoSecretsDirectoryAtAll(@TempDir Path dir) {
    // No provider configured: a developer, or CI. The import is "optional:", so
    // this must start rather than fail, and fall back to application.yml.
    Path absent = dir.resolve("never-created");

    try (ConfigurableApplicationContext context = run(absent.toString())) {
      assertEquals("", context.getEnvironment().getProperty("app.cdn.link-signing-secret"),
          "with no provider the service must still start on the application.yml fallback");
    }
  }

  @Test void treatsTheSecretAsOpaqueBytes(@TempDir Path dir) throws Exception {
    // Real secrets in this project contain '$' and '#'. Neither may be
    // interpreted, and no trailing newline may be appended or trimmed into the
    // value, or every signature this key produces is wrong.
    String awkward = "$npv$2024#not-a-comment  spaced";
    Files.write(dir.resolve("app.cdn.link-signing-secret"), awkward.getBytes(StandardCharsets.UTF_8));

    try (ConfigurableApplicationContext context = run(dir.toString())) {
      assertEquals(awkward, context.getEnvironment().getProperty("app.cdn.link-signing-secret"));
    }
  }

  @Test void doesNotDependOnAnySecretsManagerClient() {
    // The point of the whole design. If one of these is ever back on the
    // classpath, the service is coupled to one provider again and switching
    // provider stops being an infrastructure-only change.
    for (String forbidden : new String[] {
        "org.springframework.vault.core.VaultTemplate",
        "org.springframework.cloud.vault.config.VaultConfigDataLoader",
        "com.amazonaws.services.secretsmanager.AWSSecretsManager",
        "software.amazon.awssdk.services.secretsmanager.SecretsManagerClient",
        "com.azure.security.keyvault.secrets.SecretClient" }) {
      assertThrows(ClassNotFoundException.class, () -> Class.forName(forbidden),
          forbidden + " is on the classpath; secrets must stay provider-agnostic (see infra/secrets/README.md)");
    }
  }
}
