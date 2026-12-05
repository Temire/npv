package org.pario.npv.client.auth.request;

import lombok.Builder;
import lombok.Value;

/**
 * Presents the current access token of a session for renewal.
 * <p>
 * The token is normally already expired when this is sent, which is why it
 * travels in the body rather than as a bearer credential.
 */
@Value
@Builder
public class SessionRefreshRequest {
    String token;
}
