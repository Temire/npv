package org.pario.npv.api.user.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Value;

import org.pario.npv.model.enums.ChangeEvent;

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
}
