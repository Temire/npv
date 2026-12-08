package org.pario.npv.config.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.exception.UnauthorizedUserException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final HandlerExceptionResolver handlerExceptionResolver;

    private final JwtService jwtService;

    @Value("${app.permitted-paths}")
    String permittedPaths;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        try {

            final String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
//                throw new UnauthorizedUserException("Invalid or No token provided!");
            }

            final String jwt = authHeader.substring(7);
            final String userEmail = jwtService.extractUsername(jwt);
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (userEmail != null && authentication == null) {
                if (!jwtService.isTokenValid(jwt)) {
                    throw new UnauthorizedUserException("User is not authorized to acess this resource");
                }
                var authorities = jwtService.extractAuthorities(jwt).stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList();
                var authenticatedUser = new UsernamePasswordAuthenticationToken(userEmail, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authenticatedUser);
            } else {
                throw new UnauthorizedUserException("User is not authorized");
            }
            filterChain.doFilter(request, response);
        } catch (JwtException unverifiable) {
            // A token this service cannot verify is a failed authentication, not a
            // server fault. This is reached whenever a token names a key id the
            // keyring no longer holds - which is the ordinary state of a token
            // signed with a retired key once a rotation has completed - and when a
            // signature does not match. Left to the generic handler below these
            // surface as HTTP 500, so a client is told the server is broken instead
            // of being told to authenticate again, and a key retirement would look
            // like an outage to everyone still holding an old token.
            // Deliberately one uninformative message: a caller must not learn
            // whether the key id was unknown or the signature merely wrong.
            handlerExceptionResolver.resolveException(request, response, null,
                    new UnauthorizedUserException("User is not authorized"));
        } catch (Exception exception) {
            handlerExceptionResolver.resolveException(request, response, null, exception);
        }
    }
}
