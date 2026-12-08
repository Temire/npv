package org.pario.npv.config;

import lombok.RequiredArgsConstructor;
import org.pario.npv.config.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Created by Temire.Emmanuel 14/03/2023 - 10:01 am
 **/
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/favicon.ico", "/v3/api-docs/**", "/swagger-ui/index.html", "/swagger-ui.html").permitAll()
                        // Secret rotation is an operator action on the host, run at the
                        // moment the provider's materializer writes new files, so there is
                        // no user bearer token to authenticate it with. SecretsReloadApi
                        // therefore does its own access control on the connection itself -
                        // loopback socket address, no proxy headers and an optional shared
                        // token - and refuses everything else with 404. See that class.
                        .requestMatchers("/internal/secrets/**").permitAll()
                        .anyRequest().authenticated())
                .requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .cors(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }


}
