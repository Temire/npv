package org.pario.npv.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 01/04/2024 (12:35)
 */
@Value
@Builder
@Jacksonized
public class AuthJwt {
    String token;
    /** Milliseconds until this access token expires and has to be renewed. */
    long expiresIn;
    /** Epoch milliseconds at which the session ends and sign-in is required again. */
    long sessionExpiresAt;
    /** Milliseconds of inactivity that end the session, or 0 when none applies. */
    long idleTimeoutMs;
    /** The session is one the user asked to keep on this device. */
    boolean rememberMe;
}
