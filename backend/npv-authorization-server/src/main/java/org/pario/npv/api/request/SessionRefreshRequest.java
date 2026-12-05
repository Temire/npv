package org.pario.npv.api.request;

/**
 * Asks for a fresh access token for the session the presented token belongs to.
 * <p>
 * The token travels in the body rather than the Authorization header because it
 * is normally already expired, and an expired bearer token is rejected by the
 * authentication filter before a handler could see it.
 */
public class SessionRefreshRequest {

    private String token;

    public String getToken() {
        return token;
    }

    public SessionRefreshRequest setToken(String token) {
        this.token = token;
        return this;
    }
}
