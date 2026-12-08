package org.pario.npv.client.auth.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Value;

/*
 * Created by Temire - 01/04/2024 (11:15)
 */
@Value
@Builder
public class AuthRequest {
    @NotBlank
    String email;
    @NotBlank
    String password;
    /** Carries the user's choice to stay signed in through to the session policy. */
    boolean rememberMe;
}
