package org.pario.npv.config.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Asks the container to build {@link JwtService}, rather than constructing it
 * directly as the other tests do.
 *
 * <p>This exists because of a defect class the unit tests cannot see. When a
 * class gains a second constructor - typically "for tests" - Spring is left with
 * no single candidate to autowire, falls back to looking for a no-argument
 * constructor, finds none, and the service fails to start. Every unit test still
 * passes, because they all call the constructor themselves. That exact failure
 * was found in the reload work only by starting the service, so the one thing
 * these tests do is let the container resolve the bean.
 *
 * <p>It also carries the key the whole way: a key written into a provider's
 * config-tree directory, bound by the container, injected into the service, and
 * used to verify a real token. That is the full path a rotation depends on.
 */
class JwtServiceWiringTest {

    private static final String KEY = "d2lyaW5nLXRlc3Qta2V5LW5vdC1hLWRlcGxveWVkLXNlY3JldC0xMjM";

    @Configuration
    @Import(JwtService.class)
    @EnableConfigurationProperties(JwtKeyring.class)
    static class Wiring {
        // No manual bean definition on purpose: the container must satisfy
        // JwtService's constructor itself, which is the thing under test.
    }

    private ConfigurableApplicationContext run(Path secretsDir) {
        SpringApplication application = new SpringApplication(Wiring.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        return application.run(
                "--spring.config.import=optional:configtree:" + secretsDir + "/",
                "--security.jwt.expiration-time=900000",
                "--app.resourceid=test-resource");
    }

    @Test
    void theContainerCanBuildJwtServiceWithItsKeyring(@TempDir Path secretsDir) throws Exception {
        write(secretsDir, "security.jwt.secret-keys.v2", KEY);
        write(secretsDir, "security.jwt.active-key-id", "v2");

        try (ConfigurableApplicationContext context = run(secretsDir)) {
            JwtKeyring keyring = context.getBean(JwtKeyring.class);
            JwtService service = context.getBean(JwtService.class);

            assertNotNull(keyring);
            assertNotNull(service);
            assertEquals("v2", keyring.activeKeyId());

            // The key materialized by a provider is the key the service verifies
            // with. Resolving the bean is not enough; this proves it is wired.
            String token = Jwts.builder()
                    .setSubject("owner@example.invalid")
                    .claim("resource-ids", "test-resource")
                    .setIssuedAt(new Date())
                    .setExpiration(new Date(System.currentTimeMillis() + 900_000))
                    .setHeaderParam("kid", "v2")
                    .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY)), SignatureAlgorithm.HS256)
                    .compact();

            assertEquals("owner@example.invalid", service.extractUsername(token));
        }
    }

    private void write(Path directory, String property, String value) throws Exception {
        Path file = directory.resolve(property);
        Files.createDirectories(file.getParent());
        Files.write(file, value.getBytes(StandardCharsets.UTF_8));
    }
}
