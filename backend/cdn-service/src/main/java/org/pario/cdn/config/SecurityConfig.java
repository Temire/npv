package org.pario.cdn.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Created by  Temire.Emmanuel 14/03/2023 - 10:01 am
 **/
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    /**
     * The customer and admin applications preview a stored document in place, inside an inline
     * frame pointed at a signed link. Spring Security's default X-Frame-Options: DENY blocked
     * that, so a preview rendered as an empty panel. Framing is now allowed to the configured
     * application origins only, which is narrower than the header it replaces.
     */
    @org.springframework.beans.factory.annotation.Value("${app.cdn.allowed-origins:http://localhost:5174,http://localhost:5175}")
    private String[] allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .headers(headers -> headers
                        .frameOptions(frame -> frame.disable())
                        .contentSecurityPolicy(policy -> policy.policyDirectives(
                                "frame-ancestors 'self' " + String.join(" ", allowedOrigins))))
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        // Permit all options requests for CORS preflight checks
                        .requestMatchers("/actuator/health", "/public").permitAll()
                        .anyRequest().permitAll()
                )
                        .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                        .csrf(AbstractHttpConfigurer::disable)
                        .cors(AbstractHttpConfigurer::disable)
                        .httpBasic(AbstractHttpConfigurer::disable)
                        .formLogin(AbstractHttpConfigurer::disable);

        return http.build();
    }
}
