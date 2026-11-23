package org.pario.npv.config.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.security.Key;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

@Slf4j
@Service
public class JwtService {
    @Value("${security.jwt.secret-key}")
    private String secretKey;

    @Value("${security.jwt.expiration-time}")
    private long jwtExpiration;

    @Value("${app.resourceid}")
    String resourceId;

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractResourceId(String token) {
        final Claims claims = extractAllClaims(token);
        log.info("Claims:{}", claims);
        return  claims.get("resource-ids", String.class);
    }

    public List<SimpleGrantedAuthority> extractAuthorities(String token) {
        Object roles = extractAllClaims(token).get("roles");
        if (!(roles instanceof Collection<?> roleClaims)) return List.of();
        return roleClaims.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(role -> role.equals("ROLE_ADMIN") || role.equals("ROLE_SUPER_ADMIN"))
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public long getExpirationTime() {
        return jwtExpiration;
    }


    public boolean isTokenValid(String token) {
        final String audience = extractResourceId(token);
        List<String> aud = Arrays.asList(audience.split(","));
        return !isTokenExpired(token) && aud.contains(resourceId);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        return Jwts
                .parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
