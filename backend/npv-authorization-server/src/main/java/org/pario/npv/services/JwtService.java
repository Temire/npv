package org.pario.npv.services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class JwtService {

    /** Identifies the sign-in a token belongs to, across renewals. */
    public static final String CLAIM_SESSION_ID = "sid";
    /** The holder asked to stay signed in on this device. */
    public static final String CLAIM_REMEMBER_ME = "rmb";
    /** Epoch milliseconds at which the whole session ends. */
    public static final String CLAIM_SESSION_EXPIRES_AT = "sxp";
    /** Milliseconds of inactivity that end the session, or 0 for none. */
    public static final String CLAIM_IDLE_TIMEOUT = "idl";
    /** Guards against a token minted for one purpose being used for another. */
    public static final String CLAIM_TOKEN_TYPE = "typ";
    public static final String TYPE_ACCESS = "access";

    /**
     * The keys a token may be signed with. New tokens are signed with the active
     * one and name it in their {@code kid} header; see {@link JwtKeyring}.
     */
    private final JwtKeyring keyring;

    /**
     * One constructor, annotated on purpose. A second constructor added "for
     * tests" leaves Spring with no single autowire candidate, which fails context
     * start-up while every unit test still passes.
     */
    @Autowired
    public JwtService(JwtKeyring keyring) {
        this.keyring = keyring;
    }

    @Value("${security.jwt.expiration-time}")
    private long jwtExpiration;
    @Value("${security.user-resourceids}")
    private String userAudience;

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Mints an access token for an open session, as at {@code now}.
     * <p>
     * The token's own expiry is the sooner of the access lifetime and the end of
     * the session, so a token is never valid after the session that produced it.
     * The caller supplies {@code now} because the session's limits were measured
     * on its clock, and {@code iat} is what a later renewal reads back as the
     * last time this session was used.
     */
    public String generateToken(UserDetails userDetails, SessionClaims session, long now) {
        // Debug, not info: a token is now minted on every renewal, not once a day.
        log.debug("Audiences:: {}", userAudience);
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("resource-ids", userAudience);
        extraClaims.put("roles", userDetails.getAuthorities().stream()
                .map(Object::toString)
                .toList());
        extraClaims.put(CLAIM_TOKEN_TYPE, TYPE_ACCESS);
        extraClaims.put(CLAIM_SESSION_ID, session.sessionId());
        extraClaims.put(CLAIM_REMEMBER_ME, session.rememberMe());
        extraClaims.put(CLAIM_SESSION_EXPIRES_AT, session.sessionExpiresAt());
        extraClaims.put(CLAIM_IDLE_TIMEOUT, session.idleTimeoutMs());

        long expiresAt = Math.min(now + jwtExpiration, session.sessionExpiresAt());
        return buildToken(extraClaims, userDetails, now, expiresAt);
    }

    /** The access-token lifetime. Not the session lifetime; see SessionProperties. */
    public long getExpirationTime() {
        return jwtExpiration;
    }

    private String buildToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails,
            long issuedAt,
            long expiresAt
    ) {

        return Jwts
                .builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(issuedAt))
                .setExpiration(new Date(expiresAt))
                // Names the key that signed this token, so it can still be verified
                // after the platform has moved on to a newer one. Every verifier
                // reads this; see JwtKeyring.
                .setHeaderParam(JwsHeader.KEY_ID, keyring.activeKeyId())
                .signWith(keyring.activeKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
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
                // Resolved per token from its kid. This service parses its own
                // tokens on the renewal path, so it must accept a token signed
                // with a key that is no longer the active one.
                .setSigningKeyResolver(keyring.resolver())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Reads the claims of a token whose access lifetime may already have run out.
     * <p>
     * Renewal has to accept an expired access token: the short access lifetime is
     * what makes a leaked token cheap, and an inactivity limit longer than that
     * lifetime would be unreachable if the holder had to present a live token to
     * renew. Everything else is still checked — the signature must verify, and the
     * session limits in the claims are enforced by {@link SessionService}. Only the
     * {@code exp} claim is tolerated here, and only for renewal.
     */
    public Claims claimsAllowingExpiredAccessToken(String token) {
        try {
            return extractAllClaims(token);
        } catch (ExpiredJwtException expired) {
            return expired.getClaims();
        }
    }
}
