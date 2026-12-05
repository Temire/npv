package org.pario.npv.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Single-recipient email request. This is the contract the platform services
 * use for transactional mail.
 */
public record EmailRequest(

        @NotBlank(message = "toEmail is required")
        @Email(message = "Recipient email must be valid")
        @Size(max = 255, message = "Recipient email must not exceed 255 characters")
        String toEmail,

        @NotBlank(message = "subject is required")
        @Size(max = 150, message = "Email subject must not exceed 150 characters")
        String subject,

        @NotBlank(message = "message is required")
        String message) {
}
