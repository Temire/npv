package org.pario.npv.services;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.pario.npv.config.SessionProperties;
import org.pario.npv.model.Role;
import org.pario.npv.model.RoleEnum;
import org.pario.npv.model.User;
import org.pario.npv.repo.UserRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The JWT key rotation lifecycle, start to finish, on real signed tokens.
 *
 * <p>The property under test is the one that makes rotation possible at all: a
 * token issued before a rotation must keep verifying after it, and a key that
 * has been removed from the keyring must stop being accepted. Both halves
 * matter - the first is why rotation does not sign everyone out, the second is
 * why a retired key does not stay live forever.
 *
 * <p>Test keys are generated here and are not deployed material.
 */
class JwtKeyRotationTest {

    /** Test-only material, Base64 as the real setting is. Not a deployed key. */
    private static final String KEY_V1 = "dGVzdC1qd3Qta2V5LXZlcnNpb24tb25lLTEyMzQ1Njc4OTAxMjM0";
    private static final String KEY_V2 = "dGVzdC1qd3Qta2V5LXZlcnNpb24tdHdvLTEyMzQ1Njc4OTAxMjM0NTY";

    private static final long ACCESS_TTL = Duration.ofMinutes(15).toMillis();

    private final UserRepository users = mock(UserRepository.class);

    // ---------------------------------------------------------------- lifecycle

    @Test
    void aTokenIssuedBeforeARotationStillVerifiesAfterIt() {
        // Before: one key, no keyring, exactly today's configuration.
        JwtKeyring before = keyring(KEY_V1, Map.of(), "");
        String issuedBeforeRotation = sign(before);

        assertEquals("v1", keyId(issuedBeforeRotation),
                "a token must name the key that signed it, or rotation has nothing to go on");

        // After: the new key is added and made active. The old key STAYS.
        JwtKeyring after = keyring(KEY_V1, Map.of("v2", KEY_V2), "v2");

        assertNotNull(parse(after, issuedBeforeRotation),
                "the token minted before the rotation must still verify, or every "
                        + "signed-in user is signed out by the rotation");

        String issuedAfterRotation = sign(after);
        assertEquals("v2", keyId(issuedAfterRotation), "new tokens use the new key");
        assertNotNull(parse(after, issuedAfterRotation));
        assertNotEquals(signature(issuedBeforeRotation), signature(issuedAfterRotation),
                "the two tokens must genuinely be signed with different keys");
    }

    @Test
    void onceTheOldKeyIsRemovedTheTokensItSignedAreRefused() {
        JwtKeyring withBothKeys = keyring(KEY_V1, Map.of("v2", KEY_V2), "v2");
        String oldToken = sign(keyring(KEY_V1, Map.of(), ""));
        String newToken = sign(withBothKeys);

        // The end of the rotation: the retired key is dropped from the keyring.
        JwtKeyring retired = keyring("", Map.of("v2", KEY_V2), "v2");

        assertThrows(JwtException.class, () -> parse(retired, oldToken),
                "a retired key must stop verifying when removed, not linger");
        assertNotNull(parse(retired, newToken), "the current key still works");
        assertNull(retired.keyFor("v1"));
    }

    @Test
    void aTokenFromBeforeVersioningExistedHasNoKeyIdAndVerifiesUnderTheLegacyKey() {
        // Every token in circulation when this change deploys looks like this: no
        // kid header at all. If these stopped verifying, deploying the keyring
        // would itself sign everyone out.
        String unversioned = Jwts.builder()
                .setSubject("owner@example.invalid")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TTL))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY_V1)), SignatureAlgorithm.HS256)
                .compact();

        assertNull(keyId(unversioned), "precondition: this token carries no kid");

        JwtKeyring current = keyring(KEY_V1, Map.of("v2", KEY_V2), "v2");
        assertEquals("owner@example.invalid", parse(current, unversioned).getSubject(),
                "a token with no kid must be verified under the legacy key");
    }

    @Test
    void aTokenNamingAKeyThisDeploymentDoesNotHoldIsRefused() {
        JwtKeyring keyring = keyring(KEY_V1, Map.of(), "");

        // kid is attacker-controlled, so it is only ever a lookup into the local
        // keyring. An unknown id must fail like a bad signature, and must not
        // fall back to any key we do hold.
        String forged = Jwts.builder()
                .setSubject("attacker@example.invalid")
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TTL))
                .setHeaderParam("kid", "v99")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY_V1)), SignatureAlgorithm.HS256)
                .compact();

        assertThrows(JwtException.class, () -> parse(keyring, forged));
    }

    @Test
    void aKeyIdCannotBeUsedToSmuggleADifferentKeysSignature() {
        // Signed with v2 but claiming v1: the verifier must check the signature
        // with the key the id names, so this fails.
        String mislabelled = Jwts.builder()
                .setSubject("attacker@example.invalid")
                .setExpiration(new Date(System.currentTimeMillis() + ACCESS_TTL))
                .setHeaderParam("kid", "v1")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY_V2)), SignatureAlgorithm.HS256)
                .compact();

        JwtKeyring keyring = keyring(KEY_V1, Map.of("v2", KEY_V2), "v2");
        assertThrows(JwtException.class, () -> parse(keyring, mislabelled));
    }

    // ------------------------------------------------------------- keyring edges

    @Test
    void withNoKeyringConfiguredBehaviourIsExactlyWhatItWasBefore() {
        JwtKeyring keyring = keyring(KEY_V1, Map.of(), "");

        assertEquals("v1", keyring.activeKeyId(), "the legacy id is the default active id");
        assertNotNull(keyring.keyFor(null), "a token with no kid uses the single key");
        assertNotNull(keyring.keyFor("v1"));
        assertEquals(keyring.keyFor(null), keyring.keyFor("v1"));
    }

    @Test
    void anUnusableKeyIsReportedAndTreatedAsAbsentRatherThanBreakingTheOthers() {
        // "not base64 at all" would throw out of hmacShaKeyFor. One broken entry
        // must not stop the keys either side of it from verifying.
        JwtKeyring keyring = keyring(KEY_V1, Map.of("v2", "!!! not base64 !!!"), "");

        assertNull(keyring.keyFor("v2"));
        assertNotNull(keyring.keyFor("v1"));
    }

    @Test
    void signingWithAnActiveIdThatHasNoKeyFailsLoudlyInsteadOfSigningWithSomethingElse() {
        JwtKeyring misconfigured = keyring(KEY_V1, Map.of(), "v7");

        IllegalStateException refused = assertThrows(IllegalStateException.class, misconfigured::activeKey);
        assertTrue(refused.getMessage().contains("v7"));
        // Named, never valued.
        assertTrue(!refused.getMessage().contains(KEY_V1));
    }

    // ----------------------------------------------------- provider delivery

    @Configuration
    @EnableConfigurationProperties(JwtKeyring.class)
    static class MinimalConfig {
        // Only configuration binding is under test here, not the service's beans.
    }

    @Test
    void aKeyringArrivesFromAProviderWrittenConfigTreeDirectory(@TempDir Path dir) throws Exception {
        // Exactly the shape infra/secrets/materialize.ps1 writes: one file per
        // Spring property, the file name being the property name. A keyring is a
        // map, so this is the step that has to be proven rather than assumed.
        write(dir, "security.jwt.secret-keys.v1", KEY_V1);
        write(dir, "security.jwt.secret-keys.v2", KEY_V2);
        write(dir, "security.jwt.active-key-id", "v2");

        SpringApplication application = new SpringApplication(MinimalConfig.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (ConfigurableApplicationContext context =
                     application.run("--spring.config.import=optional:configtree:" + dir + "/")) {
            JwtKeyring keyring = context.getBean(JwtKeyring.class);

            assertEquals("v2", keyring.activeKeyId());
            assertNotNull(keyring.keyFor("v2"));
            assertNotNull(keyring.keyFor("v1"), "the retired key must still arrive");
            assertNull(keyring.keyFor("v3"));
        }
    }

    @Test
    void aKeyringAlsoArrivesWhenTheProviderNestsItAsDirectories(@TempDir Path dir) throws Exception {
        // The other shape a provider may produce - Vault/OpenBao Agent templates
        // and Kubernetes secret mounts both tend to nest.
        write(dir, "security/jwt/secret-keys/v1", KEY_V1);
        write(dir, "security/jwt/secret-keys/v2", KEY_V2);
        write(dir, "security/jwt/active-key-id", "v2");

        SpringApplication application = new SpringApplication(MinimalConfig.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        try (ConfigurableApplicationContext context =
                     application.run("--spring.config.import=optional:configtree:" + dir + "/")) {
            JwtKeyring keyring = context.getBean(JwtKeyring.class);

            assertEquals("v2", keyring.activeKeyId());
            assertNotNull(keyring.keyFor("v2"));
            assertNotNull(keyring.keyFor("v1"));
        }
    }

    // ------------------------------------------------------------------ helpers

    private JwtKeyring keyring(String legacyKey, Map<String, String> keys, String activeId) {
        JwtKeyring keyring = new JwtKeyring();
        keyring.setSecretKey(legacyKey);
        keyring.setSecretKeys(new java.util.LinkedHashMap<>(keys));
        keyring.setActiveKeyId(activeId);
        keyring.setLegacyKeyId("v1");
        return keyring;
    }

    /** Mints a token exactly as a sign-in does, through the real session path. */
    private String sign(JwtKeyring keyring) {
        JwtService jwtService = new JwtService(keyring);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", ACCESS_TTL);
        ReflectionTestUtils.setField(jwtService, "userAudience", "user-service");
        SessionService sessions = new SessionService(
                jwtService,
                new SessionProperties(Duration.ofMinutes(30).toMillis(),
                        Duration.ofHours(12).toMillis(),
                        Duration.ofDays(30).toMillis()),
                users,
                // Real time, not a fixed instant: these tokens are parsed for
                // real, so they have to be live while the test runs.
                Clock.systemUTC());
        User user = new User().setEmail("owner@example.invalid").setRole(new Role().setName(RoleEnum.USER));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        return sessions.open(user, false).token();
    }

    /** Verifies a token the way every service does, through the keyring resolver. */
    private io.jsonwebtoken.Claims parse(JwtKeyring keyring, String token) {
        return Jwts.parserBuilder()
                .setSigningKeyResolver(keyring.resolver())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /** The kid header, read without verifying anything. */
    private String keyId(String token) {
        String headerJson = new String(
                java.util.Base64.getUrlDecoder().decode(token.substring(0, token.indexOf('.'))),
                StandardCharsets.UTF_8);
        int at = headerJson.indexOf("\"kid\"");
        if (at < 0) {
            return null;
        }
        int open = headerJson.indexOf('"', headerJson.indexOf(':', at)) + 1;
        return headerJson.substring(open, headerJson.indexOf('"', open));
    }

    private String signature(String token) {
        return token.substring(token.lastIndexOf('.') + 1);
    }

    private void write(Path directory, String property, String value) throws Exception {
        Path file = directory.resolve(property);
        Files.createDirectories(file.getParent());
        Files.write(file, value.getBytes(StandardCharsets.UTF_8));
    }
}
