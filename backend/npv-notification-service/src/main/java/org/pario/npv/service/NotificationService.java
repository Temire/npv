package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import org.pario.npv.api.request.NotificationRequest;
import org.pario.npv.exception.InvalidNotificationRequestException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailNotificationService emailService;

    public void process(NotificationRequest request) {

        boolean emailRequested = isEmailRequest(request);
        boolean smsRequested   = isSmsRequest(request);

        if (!emailRequested && !smsRequested) {
            throw new InvalidNotificationRequestException(
                    "At least one notification channel (EMAIL or SMS) must be provided"
            );
        }

        if (emailRequested) {
            validateEmailRequest(request);
            emailService.sendEmail(
                    request.getRecipientEmail(),
                    request.getEmailSubject(),
                    request.getEmailMessage()
            );
        }

        if (smsRequested) {
            validateSmsRequest(request);
            // smsService.sendSms(...)
        }
    }

    // ---------------- Validation ----------------

    private void validateEmailRequest(NotificationRequest request) {
        if (!StringUtils.hasText(request.getRecipientEmail())) {
            throw new InvalidNotificationRequestException("recipientEmail is required for email notifications");
        }
        if (!StringUtils.hasText(request.getEmailSubject())) {
            throw new InvalidNotificationRequestException("emailSubject is required for email notifications");
        }
        if (!StringUtils.hasText(request.getEmailMessage())) {
            throw new InvalidNotificationRequestException("emailMessage is required for email notifications");
        }
    }

    private void validateSmsRequest(NotificationRequest request) {
        if (!StringUtils.hasText(request.getRecipientMobileNo())) {
            throw new InvalidNotificationRequestException("recipientMobileNo is required for SMS notifications");
        }
        if (!StringUtils.hasText(request.getSmsSenderName())) {
            throw new InvalidNotificationRequestException("smsSenderName is required for SMS notifications");
        }
        if (!StringUtils.hasText(request.getSmsMessage())) {
            throw new InvalidNotificationRequestException("smsMessage is required for SMS notifications");
        }
    }

    // ---------------- Channel Detection ----------------

    private boolean isEmailRequest(NotificationRequest request) {
        return StringUtils.hasText(request.getRecipientEmail())
               || StringUtils.hasText(request.getEmailSubject())
               || StringUtils.hasText(request.getEmailMessage());
    }

    private boolean isSmsRequest(NotificationRequest request) {
        return StringUtils.hasText(request.getRecipientMobileNo())
               || StringUtils.hasText(request.getSmsSenderName())
               || StringUtils.hasText(request.getSmsMessage());
    }
}
