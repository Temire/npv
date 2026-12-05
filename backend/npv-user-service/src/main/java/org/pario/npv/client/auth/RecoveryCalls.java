package org.pario.npv.client.auth;

import org.springframework.web.client.RestClientResponseException;

import java.util.function.Supplier;

/**
 * The authorization server owns the recovery challenge, so a rejected code
 * arrives here as a client error from an outbound call. Without this the
 * generic advice would report a 500 for an ordinary wrong or expired code.
 * Every rejection is reported with one message, so a caller cannot tell an
 * unknown challenge from a wrong code.
 */
public final class RecoveryCalls {

    public static final String REJECTED = "The code or session is invalid or expired. Request a new code.";
    private static final String UNAVAILABLE = "Password recovery is unavailable right now. Please try again.";

    private RecoveryCalls() {
    }

    public static <T> T call(Supplier<T> call) {
        try {
            return call.get();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                throw new IllegalArgumentException(REJECTED);
            }
            throw new IllegalStateException(UNAVAILABLE);
        }
    }
}
