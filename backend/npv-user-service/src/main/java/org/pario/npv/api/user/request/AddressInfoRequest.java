package org.pario.npv.api.user.request;

/*
 * Created by Temire - 22/03/2024 (10:58)
 */

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import lombok.Value;

@Value
public class AddressInfoRequest {
    @NotNull(message = "User ID is required")
    long userId;

    @NotBlank(message = "Address line 1 is required")
    String addressLine1;

    String addressLine2;

    @NotBlank(message = "City is required")
    String city;

    @NotBlank(message = "State is required")
    String state;

    @NotBlank(message = "Country is required")
    String country;

/*    @NotBlank(message = "Postal code is required")
    @Pattern(regexp="^[a-zA-Z0-9]+$", message = "Postal code must contain only letters and numbers")*/
    String postalCode;
}
