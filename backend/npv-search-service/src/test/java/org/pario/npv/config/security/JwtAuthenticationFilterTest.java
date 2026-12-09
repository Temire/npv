package org.pario.npv.config.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.mvc.annotation.ResponseStatusExceptionResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A token the service cannot accept must yield 401 and must not reach the controller. */
class JwtAuthenticationFilterTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final JwtAuthenticationFilter filter =
            new JwtAuthenticationFilter(new ResponseStatusExceptionResolver(), jwtService);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void malformedTokenIsUnauthorized() throws Exception {
        when(jwtService.extractUsername("bad")).thenThrow(new MalformedJwtException("bad"));
        assertRejected("bad");
    }

    @Test
    void expiredTokenIsUnauthorized() throws Exception {
        when(jwtService.extractUsername("old")).thenThrow(new ExpiredJwtException(null, null, "expired"));
        assertRejected("old");
    }

    @Test
    void tokenFailingValidationIsUnauthorized() throws Exception {
        when(jwtService.extractUsername("foreign")).thenReturn("user@example.com");
        when(jwtService.isTokenValid("foreign")).thenReturn(false);
        assertRejected("foreign");
    }

    private void assertRejected(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/search/entitlement");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertEquals(401, response.getStatus());
        verify(chain, never()).doFilter(any(), any());
    }
}
