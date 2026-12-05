package org.pario.npv.services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.config.SessionProperties;
import org.pario.npv.exceptions.SessionEndedException;
import org.pario.npv.exceptions.SessionEndedException.Reason;
import org.pario.npv.model.User;
import org.pario.npv.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

/**
 * Owns how long a sign-in lasts.
 * <p>
 * Sessions used to be a single 24-hour token with no way to end or extend it,
 * which meant a signed-in browser stayed signed in for a day whether or not
 * anyone was using it. A session now has an end decided at sign-in and, unless
 * the holder asked to stay signed in on the device, an inactivity limit as
 * well. Renewal is the only way to keep going, and renewal re-checks both
 * limits here rather than trusting the caller, so the timeout is enforced by
 * this service and not by the browser that displays the countdown.
 */
@Slf4j
@Service
public class SessionService {

    private final JwtService jwtService;
    private final SessionProperties sessionProperties;
    private final UserRepository users;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public SessionService(JwtService jwtService, SessionProperties sessionProperties, UserRepository users) {
        this(jwtService, sessionProperties, users, Clock.systemUTC());
    }

    SessionService(JwtService jwtService, SessionProperties sessionProperties, UserRepository users, Clock clock) {
        this.jwtService = jwtService;
        this.sessionProperties = sessionProperties;
        this.users = users;
        this.clock = clock;
    }

    /** Opens a session for an authenticated user and issues its first access token. */
    public IssuedSession open(User user, boolean rememberMe) {
        long now = clock.millis();
        SessionClaims session = new SessionClaims(
                UUID.randomUUID().toString(),
                rememberMe,
                now + sessionProperties.sessionLifetime(rememberMe),
                sessionProperties.idleTimeout(rememberMe)
        );
        return issue(user, session, now);
    }

    /**
     * Renews the access token of a session that is still within its limits.
     * <p>
     * The presented token may already have expired — that is the ordinary case,
     * because the access lifetime is much shorter than the inactivity limit. What
     * may not have lapsed is the session itself: the absolute end and, for an
     * ordinary session, the gap since the token was last issued. That gap is the
     * inactivity measure, because a client only renews when its holder has been
     * doing something.
     */
    public IssuedSession renew(String presentedToken) {
        if (!StringUtils.hasText(presentedToken)) {
            throw new SessionEndedException(Reason.INVALID);
        }

        Claims claims;
        try {
            claims = jwtService.claimsAllowingExpiredAccessToken(presentedToken);
        } catch (JwtException | IllegalArgumentException rejected) {
            log.debug("Session renewal refused: token could not be read");
            throw new SessionEndedException(Reason.INVALID);
        }

        if (claims == null
                || !JwtService.TYPE_ACCESS.equals(claims.get(JwtService.CLAIM_TOKEN_TYPE))
                || !StringUtils.hasText(stringClaim(claims, JwtService.CLAIM_SESSION_ID))
                || claims.getIssuedAt() == null
                || !StringUtils.hasText(claims.getSubject())) {
            throw new SessionEndedException(Reason.INVALID);
        }

        long now = clock.millis();
        long sessionExpiresAt = longClaim(claims, JwtService.CLAIM_SESSION_EXPIRES_AT);
        if (sessionExpiresAt <= now) {
            throw new SessionEndedException(Reason.SESSION_EXPIRED);
        }

        long idleTimeout = longClaim(claims, JwtService.CLAIM_IDLE_TIMEOUT);
        if (idleTimeout > 0 && now - claims.getIssuedAt().getTime() > idleTimeout) {
            throw new SessionEndedException(Reason.IDLE_TIMEOUT);
        }

        Optional<User> account = users.findByEmail(claims.getSubject());
        if (account.isEmpty() || account.get().isDeleted()) {
            throw new SessionEndedException(Reason.INVALID);
        }

        SessionClaims session = new SessionClaims(
                stringClaim(claims, JwtService.CLAIM_SESSION_ID),
                booleanClaim(claims, JwtService.CLAIM_REMEMBER_ME),
                sessionExpiresAt,
                idleTimeout
        );
        return issue(account.get(), session, now);
    }

    private IssuedSession issue(User user, SessionClaims session, long now) {
        String token = jwtService.generateToken(user, session, now);
        long accessExpiresIn = Math.min(jwtService.getExpirationTime(), session.sessionExpiresAt() - now);
        return new IssuedSession(
                token,
                Math.max(accessExpiresIn, 0L),
                session.sessionExpiresAt(),
                session.idleTimeoutMs(),
                session.rememberMe()
        );
    }

    private static String stringClaim(Claims claims, String name) {
        Object value = claims.get(name);
        return value instanceof String text ? text : null;
    }

    private static long longClaim(Claims claims, String name) {
        Object value = claims.get(name);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static boolean booleanClaim(Claims claims, String name) {
        Object value = claims.get(name);
        return value instanceof Boolean flag ? flag : Boolean.parseBoolean(String.valueOf(value));
    }

    /**
     * One access token plus the limits the holder needs in order to show a
     * timeout and to renew before it is reached.
     *
     * @param token            the access token to send with requests
     * @param expiresIn        milliseconds until this token expires
     * @param sessionExpiresAt epoch milliseconds at which the session ends outright
     * @param idleTimeoutMs    milliseconds of inactivity that end the session, or 0 for none
     * @param rememberMe       the session is one the holder asked to keep on this device
     */
    public record IssuedSession(
            String token,
            long expiresIn,
            long sessionExpiresAt,
            long idleTimeoutMs,
            boolean rememberMe
    ) {
    }
}
