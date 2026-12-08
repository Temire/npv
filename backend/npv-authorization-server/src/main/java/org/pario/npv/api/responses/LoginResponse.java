package org.pario.npv.api.responses;

public class LoginResponse {
    private String token;

    /** Milliseconds until the access token itself expires. */
    private long expiresIn;

    /** Epoch milliseconds at which the whole session ends, renewals included. */
    private long sessionExpiresAt;

    /** Milliseconds of inactivity that end the session, or 0 when none applies. */
    private long idleTimeoutMs;

    /** The session is one the holder asked to keep on this device. */
    private boolean rememberMe;

    public String getToken() {
        return token;
    }

    public LoginResponse setToken(String token) {
        this.token = token;
        return this;
    }

    public long getExpiresIn() {
        return expiresIn;
    }

    public LoginResponse setExpiresIn(long expiresIn) {
        this.expiresIn = expiresIn;
        return this;
    }

    public long getSessionExpiresAt() {
        return sessionExpiresAt;
    }

    public LoginResponse setSessionExpiresAt(long sessionExpiresAt) {
        this.sessionExpiresAt = sessionExpiresAt;
        return this;
    }

    public long getIdleTimeoutMs() {
        return idleTimeoutMs;
    }

    public LoginResponse setIdleTimeoutMs(long idleTimeoutMs) {
        this.idleTimeoutMs = idleTimeoutMs;
        return this;
    }

    public boolean isRememberMe() {
        return rememberMe;
    }

    public LoginResponse setRememberMe(boolean rememberMe) {
        this.rememberMe = rememberMe;
        return this;
    }

    @Override
    public String toString() {
        return "LoginResponse{" +
                "token='" + token + '\'' +
                ", expiresIn=" + expiresIn +
                ", sessionExpiresAt=" + sessionExpiresAt +
                ", idleTimeoutMs=" + idleTimeoutMs +
                ", rememberMe=" + rememberMe +
                '}';
    }
}
