package org.pario.npv.client.auth.response;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.pario.npv.model.AuthJwt;

/*
 * Created by Temire - 01/04/2024 (11:16)
 */
@Value
@Builder
@Jacksonized
public class AuthResponse {
    String token;
    /** Milliseconds until this access token expires. */
    long expiresIn;
    /** Epoch milliseconds at which the session ends, renewals included. */
    long sessionExpiresAt;
    /** Milliseconds of inactivity that end the session, or 0 when none applies. */
    long idleTimeoutMs;
    /** The session is one the user asked to keep on this device. */
    boolean rememberMe;
}
