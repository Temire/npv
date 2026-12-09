package org.pario.npv.client.auth.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.UserRole;

/*
 * Created by Temire - 01/04/2024 (13:46)
 */
@Value
@Builder
public class CreateUserRequest {
    @NotBlank
    @Email
    String email;
    @NotBlank
    String password;
    @NotNull
    String fullName;
    /** Administrator level for {@code POST /admins} (ADMIN or SUPER_ADMIN); null on sign-up. */
    String role;
}
