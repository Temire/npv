package org.pario.npv.config.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The verifying half of JWT key rotation, from a consuming service's point of
 * view. The authorization server signs; this service only checks.
 *
 * <p>What is being pinned here is the behaviour that decides whether a rotation
 * is an outage: during the overlap this service holds both keys and must accept
 * tokens signed with either, and it must keep accepting the tokens that were
 * already in circulation when the keyring was deployed.
 *
 * <p>Test keys are generated here and are not deployed material.
 */
class JwtKeyringVerificationTest {

    private static final String KEY_V1 = "ZG9jLXNlcnZpY2Uta2V5LXZlcnNpb24tb25lLTEyMzQ1Njc4OTA";
    private static final String KEY_V2 = "ZG9jLXNlcnZpY2Uta2V5LXZlcnNpb24tdHdvLTEyMzQ1Njc4OTA";

    @Test
    void duringARotationBothTheOldAndTheNewKeyAreAccepted() {
        // The overlap window: the signer may still be on v1 or already on v2, and
        // this service cannot know which token it will be handed next.
        JwtService service = service(KEY_V1, Map.of("v2", KEY_V2));

        String signedWithOldKey = token(KEY_V1, "v1");
        String signedWithNewKey = token(KEY_V2, "v2");

        assertEquals("owner@example.invalid", service.extractUsername(signedWithOldKey));
        assertEquals("owner@example.invalid", service.extractUsername(signedWithNewKey));
        assertTrue(service.isTokenValid(signedWithOldKey));
        assertTrue(service.isTokenValid(signedWithNewKey));
    }

    @Test
    void aTokenIssuedBeforeVersioningHasNoKeyIdAndIsStillAccepted() {
        // Deploying this must not sign out anyone who is already signed in.
        JwtService service = service(KEY_V1, Map.of("v2", KEY_V2));

        assertEquals("owner@example.invalid", service.extractUsername(token(KEY_V1, null)));
    }

    @Test
    void onceTheOldKeyIsGoneTheTokensItSignedAreRefused() {
        JwtService service = service("", Map.of("v2", KEY_V2));

        assertThrows(JwtException.class, () -> service.extractUsername(token(KEY_V1, "v1")));
        assertEquals("owner@example.invalid", service.extractUsername(token(KEY_V2, "v2")));
    }

    @Test
    void aTokenNamingAnUnknownKeyIsRefusedRatherThanCheckedAgainstWhateverWeHold() {
        JwtService service = service(KEY_V1, Map.of());

        assertThrows(JwtException.class, () -> service.extractUsername(token(KEY_V1, "v99")));
    }

    @Test
    void aTokenSignedWithOneKeyButNamingAnotherIsRefused() {
        JwtService service = service(KEY_V1, Map.of("v2", KEY_V2));

        assertThrows(JwtException.class, () -> service.extractUsername(token(KEY_V2, "v1")));
        assertThrows(JwtException.class, () -> service.extractUsername(token(KEY_V1, "v2")));
    }

    @Test
    void aTokenForAnotherServiceIsStillRefusedWhateverKeySignedIt() {
        // Rotation must not quietly widen what a token is accepted for.
        JwtService service = service(KEY_V1, Map.of("v2", KEY_V2));

        String forSearchServiceOnly = Jwts.builder()
                .setSubject("owner@example.invalid")
                .claim("resource-ids", "search-service")
                .setExpiration(new Date(System.currentTimeMillis() + 900_000))
                .setHeaderParam("kid", "v2")
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(KEY_V2)), SignatureAlgorithm.HS256)
                .compact();

        assertFalse(service.isTokenValid(forSearchServiceOnly));
    }

    private JwtService service(String legacyKey, Map<String, String> keys) {
        JwtKeyring keyring = new JwtKeyring();
        keyring.setSecretKey(legacyKey);
        keyring.setSecretKeys(new LinkedHashMap<>(keys));
        keyring.setActiveKeyId("");
        keyring.setLegacyKeyId("v1");
        JwtService service = new JwtService(keyring);
        ReflectionTestUtils.setField(service, "resourceId", "document-service");
        ReflectionTestUtils.setField(service, "jwtExpiration", 900_000L);
        return service;
    }

    /** A token as the authorization server mints it, signed with the given key. */
    private String token(String base64Key, String keyId) {
        var builder = Jwts.builder()
                .setSubject("owner@example.invalid")
                .claim("resource-ids", "document-service,search-service")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 900_000));
        if (keyId != null) {
            builder.setHeaderParam("kid", keyId);
        }
        return builder
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Key)), SignatureAlgorithm.HS256)
                .compact();
    }
}
