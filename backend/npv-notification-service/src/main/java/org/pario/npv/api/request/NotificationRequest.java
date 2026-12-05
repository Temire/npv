package org.pario.npv.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
@AllArgsConstructor
public class NotificationRequest {

    // ---- Email ----
    @Email(message = "Recipient email must be valid")
    String recipientEmail;

    @Size(max = 150, message = "Email subject must not exceed 150 characters")
    String emailSubject;

    String emailMessage;

    // ---- SMS ----
    @Size(min = 10, max = 15, message = "Recipient mobile number must be valid")
    String recipientMobileNo;

    @Size(max = 11, message = "SMS sender name must not exceed 11 characters")
    String smsSenderName;

    @Size(max = 160, message = "SMS message must not exceed 160 characters")
    String smsMessage;
}