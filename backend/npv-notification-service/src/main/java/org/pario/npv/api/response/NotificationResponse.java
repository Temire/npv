package org.pario.npv.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Response shared by every notification endpoint. {@code message} is the only
 * field callers must understand; the passcode timings are advisory so a UI can
 * render an expiry countdown and a resend button.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NotificationResponse(String message, Long expiresInSeconds, Long resendAfterSeconds) {

    public static NotificationResponse of(String message) {
        return new NotificationResponse(message, null, null);
    }
}
