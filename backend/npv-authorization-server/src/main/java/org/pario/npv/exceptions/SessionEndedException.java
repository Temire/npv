package org.pario.npv.exceptions;

/**
 * A session can no longer be renewed, so its holder has to sign in again.
 * <p>
 * The reason is reported separately from the message because the caller is a
 * service, not a person: it needs to distinguish "stopped being used" from
 * "ran out" without parsing prose. The message stays deliberately uniform so
 * that a presented token cannot be probed for which rule it broke.
 */
public class SessionEndedException extends RuntimeException {

    public enum Reason {
        /** The session was not used for longer than its inactivity limit. */
        IDLE_TIMEOUT,
        /** The session reached the end that was fixed when it opened. */
        SESSION_EXPIRED,
        /** The presented token is not a renewable access token for a live account. */
        INVALID
    }

    private static final String MESSAGE = "Your session has ended. Please sign in again.";

    private final Reason reason;

    public SessionEndedException(Reason reason) {
        super(MESSAGE);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
