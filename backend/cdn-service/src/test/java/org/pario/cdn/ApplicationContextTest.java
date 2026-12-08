package org.pario.cdn;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pario.cdn.api.SecretsReloadApi;
import org.pario.cdn.api.SignedDownloadApi;
import org.pario.cdn.config.ReloadableSecrets;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Starts the real application context, with real component scanning.
 *
 * <p>This exists because of a defect it would have caught and the unit tests did
 * not: {@link ReloadableSecrets} gained a second (private) constructor for its
 * test factory, which left Spring with no single candidate to autowire, so it
 * looked for a no-argument constructor, found none, and the service failed to
 * start. Every unit test still passed, because they all construct the class
 * directly. Nothing short of building the context catches that, so the context
 * is built here.
 */
class ApplicationContextTest {

  @Test void startsWithEveryBeanTheSecretsLayerNeeds(@TempDir Path secretsDir) throws Exception {
    Files.write(secretsDir.resolve("app.cdn.link-signing-secret"),
        "context-test-signing-key-at-least-32-chars".getBytes(StandardCharsets.UTF_8));

    // A servlet context on an ephemeral port, because SecurityConfig needs the
    // web infrastructure. Anything less than this is not the context the service
    // actually starts with, and would not have caught the defect above.
    SpringApplication application = new SpringApplication(NpvFileServiceApplication.class);
    application.setWebApplicationType(WebApplicationType.SERVLET);

    try (ConfigurableApplicationContext context = application.run(
        "--server.port=0", "--NPV_SECRETS_DIR=" + secretsDir,
        "--app.cdn.dir=" + secretsDir.resolve("storage"))) {
      // Each of these is a constructor Spring has to resolve for itself.
      assertNotNull(context.getBean(ReloadableSecrets.class));
      assertNotNull(context.getBean(SecretsReloadApi.class));
      assertNotNull(context.getBean(SignedDownloadApi.class));

      assertEquals("context-test-signing-key-at-least-32-chars",
          context.getBean(ReloadableSecrets.class).current("app.cdn.link-signing-secret"),
          "the holder must start on the materialized value, not the application.yml fallback");
      assertEquals(secretsDir.toAbsolutePath().toString(),
          context.getEnvironment().getProperty("app.secrets.dir"),
          "app.secrets.dir must resolve to the same directory the configtree import reads, "
              + "or a reload would re-read the wrong place");
    }
  }
}
