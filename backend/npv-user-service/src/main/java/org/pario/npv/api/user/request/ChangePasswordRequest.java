package org.pario.npv.api.user.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Value;

import org.pario.npv.model.enums.ChangeEvent;

import java.util.UUID;

/*
 * Created by Temire - 03/07/2024 (20:49)
 */
@Value
public class ChangePasswordRequest {
    @NotBlank
    String email;
    String otp;

    String password;
    String newPassword;

    ChangeEvent event;

    /** Returned by SEND_OTP and required by the two steps that follow it. */
    UUID challengeId;

    /** Proof that the emailed code was verified. CHANGE_PASSWORD is refused without it. */
    String resetToken;
}
