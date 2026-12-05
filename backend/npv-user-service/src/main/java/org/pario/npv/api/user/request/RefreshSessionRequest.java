package org.pario.npv.api.user.request;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Presents the access token of an existing session and asks for the next one.
 * <p>
 * The token is sent in the body because by the time a client needs to renew,
 * the token has usually expired, and an expired bearer token is rejected before
 * any handler runs.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RefreshSessionRequest {
    private String token;
}
