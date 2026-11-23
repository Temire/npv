package org.pario.npv.api.user.request;

/*
 * Created by Temire - 22/03/2024 (10:15)
 */

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Builder;
import lombok.Value;
import org.pario.npv.model.enums.Role;

@Value
@Builder
public class BasicInfoRequest {
    @NotBlank(message = "First name is required")
    String firstName;

    String middleName;

    @NotBlank(message = "Last name is required")
    String lastName;

    @NotBlank(message = "Gender is required")
    String gender;

    @NotBlank(message = "Phone number is required")
    String phone;

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    String email;

    @NotBlank(message = "Password is required")
    String password;

    /*
    * This only applies to Admin user creation
    * */
    Role role;
}
