package org.pario.npv.services;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.pario.npv.config.SessionProperties;
import org.pario.npv.exceptions.SessionEndedException;
import org.pario.npv.model.Role;
import org.pario.npv.model.RoleEnum;
import org.pario.npv.model.User;
import org.pario.npv.repo.UserRepository;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The timeout policy, exercised through real signing so that what a renewal
 * trusts is only what the token itself carries.
 */
class SessionServiceTest {

    /** Test-only signing material. Not a deployed key. */
    private static final String TEST_KEY = "dGVzdC1zZWNyZXQtZm9yLW5wdi1zZXNzaW9uLXBvbGljeS10ZXN0cy0xMjM0";

    private static final long ACCESS_TTL = Duration.ofMinutes(15).toMillis();
    private static final long IDLE = Duration.ofMinutes(30).toMillis();
    private static final long ABSOLUTE = Duration.ofHours(12).toMillis();
    private static final long REMEMBERED = Duration.ofDays(30).toMillis();

    private final UserRepository users = mock(UserRepository.class);
    private final MovableClock clock = new MovableClock(Instant.parse("2026-12-04T09:00:00Z"));
    private JwtService jwtService;
    private SessionService service;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = tokens(ACCESS_TTL);
        service = new SessionService(jwtService, new SessionProperties(IDLE, ABSOLUTE, REMEMBERED), users, clock);
        user = new User().setEmail("owner@example.invalid").setRole(new Role().setName(RoleEnum.USER));
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    @Test
    void anOrdinarySignInGetsAnInactivityLimitAndAShortAbsoluteLimit() {
        var session = service.open(user, false);

        assertFalse(session.rememberMe());
        assertEquals(IDLE, session.idleTimeoutMs());
        assertEquals(clock.millis() + ABSOLUTE, session.sessionExpiresAt());
        assertEquals(ACCESS_TTL, session.expiresIn());
    }

    @Test
    void stayingSignedInLastsThirtyDaysAndWaivesTheInactivityLimit() {
        var session = service.open(user, true);

        assertTrue(session.rememberMe());
        assertEquals(0L, session.idleTimeoutMs());
        assertEquals(clock.millis() + REMEMBERED, session.sessionExpiresAt());
    }

    @Test
    void renewalIssuesANewTokenForTheSameSessionWithoutMovingItsEnd() {
        var opened = service.open(user, false);

        clock.advance(Duration.ofMinutes(14));
        var renewed = service.renew(opened.token());

        assertNotEquals(opened.token(), renewed.token());
        assertEquals(opened.sessionExpiresAt(), renewed.sessionExpiresAt());
        assertEquals(sessionId(opened.token()), sessionId(renewed.token()));
        assertEquals(IDLE, renewed.idleTimeoutMs());
    }

    @Test
    void anOrdinarySessionIsRefusedOnceItHasBeenUnusedForTheInactivityLimit() {
        var opened = service.open(user, false);

        clock.advance(Duration.ofMinutes(31));

        var refused = assertThrows(SessionEndedException.class, () -> service.renew(opened.token()));
        assertEquals(SessionEndedException.Reason.IDLE_TIMEOUT, refused.getReason());
    }

    @Test
    void anOrdinarySessionStillInUseRenewsRightUpToTheInactivityLimit() {
        var opened = service.open(user, false);

        clock.advance(Duration.ofMinutes(30));

        assertEquals(IDLE, service.renew(opened.token()).idleTimeoutMs());
    }

    @Test
    void continuousUseCannotCarryAnOrdinarySessionPastTwelveHours() {
        var session = service.open(user, false);

        // Renewing every twenty minutes never trips the inactivity limit, so the
        // only thing that can end this session is the absolute one.
        for (int renewal = 0; renewal < 35; renewal++) {
            clock.advance(Duration.ofMinutes(20));
            session = service.renew(session.token());
        }
        assertEquals(Duration.ofMinutes(700).toMillis(), clock.millis() - (session.sessionExpiresAt() - ABSOLUTE));

        clock.advance(Duration.ofMinutes(20));
        var lastToken = session.token();
        var refused = assertThrows(SessionEndedException.class, () -> service.renew(lastToken));
        assertEquals(SessionEndedException.Reason.SESSION_EXPIRED, refused.getReason());
    }

    @Test
    void aRememberedSessionSurvivesWeeksOfDisuseButNotThirtyDays() {
        var opened = service.open(user, true);

        clock.advance(Duration.ofDays(29));
        var renewed = service.renew(opened.token());
        assertTrue(renewed.rememberMe());
        assertEquals(opened.sessionExpiresAt(), renewed.sessionExpiresAt());

        clock.advance(Duration.ofDays(2));
        var refused = assertThrows(SessionEndedException.class, () -> service.renew(renewed.token()));
        assertEquals(SessionEndedException.Reason.SESSION_EXPIRED, refused.getReason());
    }

    @Test
    void anAccessTokenNeverOutlivesTheSessionItBelongsTo() {
        var shortLived = new SessionService(
                jwtService,
                new SessionProperties(IDLE, Duration.ofMinutes(5).toMillis(), REMEMBERED),
                users,
                clock);

        var session = shortLived.open(user, false);

        assertEquals(Duration.ofMinutes(5).toMillis(), session.expiresIn());
        assertEquals(
                session.sessionExpiresAt() / 1000,
                jwtService.claimsAllowingExpiredAccessToken(session.token()).getExpiration().getTime() / 1000);
    }

    @Test
    void aClosedAccountCannotRenew() {
        var opened = service.open(user, false);
        user.setDeleted(true);

        var refused = assertThrows(SessionEndedException.class, () -> service.renew(opened.token()));
        assertEquals(SessionEndedException.Reason.INVALID, refused.getReason());
    }

    @Test
    void aTokenThisServerDidNotSignCannotRenew() {
        var elsewhere = new SessionService(
                tokens(ACCESS_TTL, "b3RoZXItc2VydmVyLXNpZ25pbmcta2V5LWZvci1ucHYtdGVzdHMtOTk5OQ=="),
                new SessionProperties(IDLE, ABSOLUTE, REMEMBERED),
                users,
                clock);

        var foreign = elsewhere.open(user, true).token();

        var refused = assertThrows(SessionEndedException.class, () -> service.renew(foreign));
        assertEquals(SessionEndedException.Reason.INVALID, refused.getReason());
    }

    @Test
    void nothingToPresentIsRefusedRatherThanIssuingASession() {
        assertEquals(
                SessionEndedException.Reason.INVALID,
                assertThrows(SessionEndedException.class, () -> service.renew("   ")).getReason());
        assertEquals(
                SessionEndedException.Reason.INVALID,
                assertThrows(SessionEndedException.class, () -> service.renew("not-a-token")).getReason());
    }

    private JwtService tokens(long accessTtl) {
        return tokens(accessTtl, TEST_KEY);
    }

    private JwtService tokens(long accessTtl, String key) {
        // The keyring replaces the single secret-key field. With no keyring entries
        // configured, the one key is filed under the legacy id, which is also the
        // active id - so these tests exercise the same single-key path as before,
        // through the mechanism that production now uses.
        JwtKeyring keyring = new JwtKeyring();
        keyring.setSecretKey(key);
        JwtService service = new JwtService(keyring);
        ReflectionTestUtils.setField(service, "jwtExpiration", accessTtl);
        ReflectionTestUtils.setField(service, "userAudience", "user-service");
        return service;
    }

    private String sessionId(String token) {
        Claims claims = jwtService.claimsAllowingExpiredAccessToken(token);
        return String.valueOf(claims.get(JwtService.CLAIM_SESSION_ID));
    }

    /** A clock the test moves, so elapsed time is exact instead of waited for. */
    private static final class MovableClock extends Clock {
        private Instant now;

        private MovableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration amount) {
            now = now.plus(amount);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public long millis() {
            return now.toEpochMilli();
        }
    }
}
