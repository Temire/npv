package org.pario.npv.config.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.exception.UnauthorizedUserException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * The same guard as npv-user-service's test of this name, for the other of the
 * two exception types the services use.
 *
 * <p>Key versioning introduced a failure mode that did not exist before it: a
 * token naming a key id this deployment no longer holds, which is the ordinary
 * state of every token signed with a retired key once a rotation has completed.
 * jjwt throws, and before the fix the filter's catch-all passed the raw
 * exception to a resolver with no mapping for it, so the caller received HTTP
 * 500 and was never told to authenticate again. A live rotation found that; no
 * unit test did.
 */
class JwtKeyRetirementStatusTest {

    /** Held by this deployment. Test material, not a deployed secret. */
    private static final String HELD = "ZG9jdW1lbnQtcmV0aXJlbWVudC10ZXN0LWtleS1oZWxkLW5vdC1yZWFs";
    /** Never held: stands in for a key that has been retired. */
    private static final String DROPPED = "ZG9jdW1lbnQtcmV0aXJlbWVudC10ZXN0LWtleS1nb25lLW5vdC1yZWFs";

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
                .claim("roles", List.of("ROLE_USER"))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 900_000))
                .setHeaderParam("kid", keyId)
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(material)), SignatureAlgorithm.HS256)
                .compact();
    }

    private Throwable resolvedFor(String bearer) throws Exception {
        HandlerExceptionResolver resolver = mock(HandlerExceptionResolver.class);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/property/certificate/all");
        request.addHeader("Authorization", "Bearer " + bearer);

        filter(resolver).doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        ArgumentCaptor<Exception> raised = ArgumentCaptor.forClass(Exception.class);
        verify(resolver).resolveException(any(), any(), isNull(), raised.capture());
        return raised.getValue();
    }

    @Test
    void aTokenSignedWithARetiredKeyIsAnAuthenticationFailureNotAServerError() throws Exception {
        assertInstanceOf(UnauthorizedUserException.class, resolvedFor(token("v1", DROPPED)),
                "a retired key id must be reported as unauthorized, not as a server fault");
    }

    @Test
    void aTokenNamingAKeyIdThatWasNeverHeldIsAlsoUnauthorized() throws Exception {
        assertInstanceOf(UnauthorizedUserException.class, resolvedFor(token("v9-forged", HELD)));
    }

    @Test
    void aTokenWhoseSignatureDoesNotMatchTheKeyItNamesIsUnauthorized() throws Exception {
        assertInstanceOf(UnauthorizedUserException.class, resolvedFor(token("v2", DROPPED)));
    }
}
