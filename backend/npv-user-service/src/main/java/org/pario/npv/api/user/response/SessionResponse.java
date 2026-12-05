package org.pario.npv.api.user.response;

import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.AuthJwt;

/**
 * The renewed session. Shaped like the {@code jwt} half of a login response so
 * that a client can apply it with the same code that applies a sign-in, and
 * deliberately without the user record: renewal must not become a way to read
 * profile data.
 */
@Value
@Builder
public class SessionResponse {
    AuthJwt jwt;
}
