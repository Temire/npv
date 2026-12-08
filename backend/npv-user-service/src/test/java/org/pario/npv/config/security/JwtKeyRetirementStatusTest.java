package org.pario.npv.config.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.exception.UserUnauthorizedException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * What status a caller actually receives when this service cannot verify a token.
 *
 * <p><b>Why this test exists.</b> Key versioning introduced a failure mode that
 * did not exist before it: a token may name a key id the deployment no longer
 * holds. That is not an edge case - it is the ordinary state of every token
 * signed with a retired key once a rotation has completed. jjwt signals it by
 * throwing, and the filter's catch-all handed the raw exception to the
 * {@link HandlerExceptionResolver}, which has no mapping for it, so the caller
 * received <b>HTTP 500</b>. A live rotation found this; no unit test did,
 * because the existing ones assert that the parse fails and never ask what the
 * client is told.
 *
 * <p>Getting this wrong is worse than untidy. A client that receives 500 does
 * not know to authenticate again, so retiring a key would look like an outage
 * to everyone still holding an old token - which defeats the point of being
 * able to retire one at all.
 */
class JwtKeyRetirementStatusTest {

    /** Held by this deployment. Test material, not a deployed secret. */
    private static final String HELD = "cmV0aXJlbWVudC10ZXN0LWtleS1oZWxkLW5vdC1kZXBsb3llZC0xMjM";
    /** Never held: stands in for a key that has been retired. */
    private static final String DROPPED = "cmV0aXJlbWVudC10ZXN0LWtleS1kcm9wcGVkLW5vdC1kZXBsb3llZC0x";

    private JwtAuthenticationFilter filter(HandlerExceptionResolver resolver) {
        JwtKeyring keyring = new JwtKeyring();
        keyring.setSecretKeys(Map.of("v2", HELD));
        keyring.setActiveKeyId("v2");

        JwtService service = new JwtService(keyring);
        ReflectionTestUtils.setField(service, "jwtExpiration", 900_000L);
        ReflectionTestUtils.setField(service, "resourceId", "test-resource");

        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(resolver, service);
        ReflectionTestUtils.setField(filter, "permittedPaths", "/none");
        return filter;
    }

    private String token(String keyId, String material) {
        return Jwts.builder()
                .setSubject("owner@example.invalid")
                .claim("resource-ids", "test-resource")
                .claim("roles", java.util.List.of("ROLE_USER"))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 900_000))
                .setHeaderParam("kid", keyId)
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(material)), SignatureAlgorithm.HS256)
                .compact();
    }

    private Throwable resolvedFor(String bearer) throws Exception {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/user/preferences");
        request.addHeader("Authorization", "Bearer " + bearer);

        filter(resolver).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        ArgumentCaptor<Exception> raised = ArgumentCaptor.forClass(Exception.class);
        verify(resolver).resolveException(any(), any(), isNull(), raised.capture());
        return raised.getValue();
    }

    @Test
    void aTokenSignedWithARetiredKeyIsAnAuthenticationFailureNotAServerError() throws Exception {
        // kid names a version this deployment has dropped.
        Throwable raised = resolvedFor(token("v1", DROPPED));

        assertInstanceOf(UserUnauthorizedException.class, raised,
                "a retired key id must be reported as unauthorized, not as a server fault");
        // One uninformative message: a caller must not learn whether the key id
        // was unknown or the signature merely wrong.
        assertEquals("User is not authorized", raised.getMessage());
    }

    @Test
    void aTokenNamingAKeyIdThatWasNeverHeldIsAlsoUnauthorized() throws Exception {
        assertInstanceOf(UserUnauthorizedException.class, resolvedFor(token("v9-forged", HELD)));
    }

    @Test
    void aTokenWhoseSignatureDoesNotMatchTheKeyItNamesIsUnauthorized() throws Exception {
        // Correct, held kid; wrong key. The verifier must check the signature
        // with the key the kid names rather than trusting the label.
        assertInstanceOf(UserUnauthorizedException.class, resolvedFor(token("v2", DROPPED)));
    }

    @Test
    void theRawJwtExceptionNeverReachesTheGenericHandler() throws Exception {
        // Guards the ordering of the catch clauses: if JwtException were caught
        // by the catch-all instead, this is what would arrive and the caller
        // would get 500 again.
        Throwable raised = resolvedFor(token("v1", DROPPED));
        assertEquals(false, raised instanceof JwtException);
    }
}
