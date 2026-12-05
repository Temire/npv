package org.pario.npv.client.notification.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 04/07/2024 (21:13)
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OTP {
    String email;
    String otp;
    /** Scopes the passcode in the notification service, e.g. PASSWORD_RESET. */
    String purpose;
}
