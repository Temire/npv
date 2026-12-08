package org.pario.npv.services;

/**
 * The identity of one sign-in, carried in every access token issued for it.
 * <p>
 * These values are fixed when the session opens and are copied unchanged into
 * each renewal, so renewing an access token can never extend the session past
 * the end that was decided at sign-in.
 *
 * @param sessionId        identifies the sign-in across its renewals
 * @param rememberMe       the holder asked to stay signed in on this device
 * @param sessionExpiresAt epoch milliseconds at which the session ends outright
 * @param idleTimeoutMs    milliseconds of inactivity that end the session, or 0 for none
 */
public record SessionClaims(
        String sessionId,
        boolean rememberMe,
        long sessionExpiresAt,
        long idleTimeoutMs
) {
}
