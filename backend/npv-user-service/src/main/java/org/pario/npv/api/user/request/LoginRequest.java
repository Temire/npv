package org.pario.npv.api.user.request;

/*
 * Created by Temire - 01/04/2024 (07:20)
 */

import jakarta.validation.constraints.NotBlank;
import lombok.Value;

@Value
public class LoginRequest {
    @NotBlank(message = "Username is required!")
    String username;
    @NotBlank(message = "Password is required!")
    String password;
}
