package org.pario.npv.api.user.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Value;
import org.pario.npv.model.enums.RegistrationStatus;

/*
 * Created by Temire - 22/03/2024 (11:17)
 */
@Value
public class UpdateUserRequest {
    @NotNull(message = "User ID is required")
    long userId;
    String phone;
    String email;
    String addressLine1; // Add address fields
    String addressLine2;
    String city;
    String state;
    String country;
    String password;
}
