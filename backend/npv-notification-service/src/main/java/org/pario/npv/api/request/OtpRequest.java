package org.pario.npv.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Issue or verify a one-time passcode. {@code otp} is only read on verification
 * and {@code purpose} scopes the passcode so unrelated flows cannot consume
 * each other's codes.
 */
public record OtpRequest(

        @NotBlank(message = "email is required")
        @Email(message = "Recipient email must be valid")
        @Size(max = 255, message = "Recipient email must not exceed 255 characters")
        String email,

        @Size(max = 9, message = "otp must not exceed 9 characters")
        String otp,

        @Size(max = 64, message = "purpose must not exceed 64 characters")
        String purpose) {
}
