package org.pario.npv.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * How long a sign-in is allowed to last.
 * <p>
 * A sign-in is not a single token with one expiry. It is a session with three
 * separate limits, and the shortest one that applies ends it:
 * <ul>
 *   <li>the access token's own lifetime, which is short so that a leaked token
 *       is useful only briefly, and which is renewed while the holder is active;</li>
 *   <li>an inactivity limit, which ends an ordinary session that has stopped
 *       being used;</li>
 *   <li>an absolute limit, which ends the session no matter how active it is.</li>
 * </ul>
 * Opting to stay signed in on a device replaces the absolute limit with the
 * longer remembered limit and waives the inactivity limit. That is the only
 * way to stay signed in beyond {@link #getAbsoluteTimeout()}, and it is still
 * capped: {@link #getRememberedTimeout()} is a cap, not a renewable window.
 */
@Component
public class SessionProperties {

    private final long idleTimeout;
    private final long absoluteTimeout;
    private final long rememberedTimeout;

    public SessionProperties(
            @Value("${security.session.idle-timeout:1800000}") long idleTimeout,
            @Value("${security.session.absolute-timeout:43200000}") long absoluteTimeout,
            @Value("${security.session.remembered-timeout:2592000000}") long rememberedTimeout
    ) {
        this.idleTimeout = idleTimeout;
        this.absoluteTimeout = absoluteTimeout;
        this.rememberedTimeout = rememberedTimeout;
    }

    /** Milliseconds of inactivity that end an ordinary session. */
    public long getIdleTimeout() {
        return idleTimeout;
    }

    /** Milliseconds after sign-in that end an ordinary session regardless of use. */
    public long getAbsoluteTimeout() {
        return absoluteTimeout;
    }

    /** Milliseconds after sign-in that end a session the user asked to keep. */
    public long getRememberedTimeout() {
        return rememberedTimeout;
    }

    /** The lifetime of the whole session for this choice of staying signed in. */
    public long sessionLifetime(boolean rememberMe) {
        return rememberMe ? rememberedTimeout : absoluteTimeout;
    }

    /**
     * The inactivity limit that applies to this session, or {@code 0} when none
     * does. A remembered session deliberately has no inactivity limit: the point
     * of the choice is that the device stays signed in while it is not in use.
     */
    public long idleTimeout(boolean rememberMe) {
        return rememberMe ? 0L : idleTimeout;
    }
}
