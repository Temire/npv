package org.pario.npv.api;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.pario.npv.api.request.EmailRequest;
import org.pario.npv.api.request.NotificationRequest;
import org.pario.npv.api.request.OtpRequest;
import org.pario.npv.api.response.NotificationResponse;
import org.pario.npv.service.NotificationService;
import org.pario.npv.service.OtpService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class Api {

    private final NotificationService notificationService;
    private final OtpService otpService;

    /**
     * Multi-channel dispatch. Retained for the services that already use it.
     */
    @PostMapping("/send")
    public ResponseEntity<String> sendNotification(
            @Valid @RequestBody NotificationRequest request) {

        notificationService.process(request);
        return ResponseEntity.ok("Notification processed successfully");
    }

    /**
     * Single-recipient transactional email.
     */
    @PostMapping("/send-email")
    public ResponseEntity<NotificationResponse> sendEmail(@Valid @RequestBody EmailRequest request) {
        notificationService.process(NotificationRequest.builder()
                .recipientEmail(request.toEmail())
                .emailSubject(request.subject())
                .emailMessage(request.message())
                .build());
        return ResponseEntity.ok(NotificationResponse.of("Email sent"));
    }

    /**
     * Issues a one-time passcode and emails it to the recipient.
     */
    @PostMapping("/send-otp")
    public ResponseEntity<NotificationResponse> sendOtp(@Valid @RequestBody OtpRequest request) {
        return ResponseEntity.ok(otpService.issue(request.email(), request.purpose()));
    }

    /**
     * Verifies and consumes a one-time passcode.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<NotificationResponse> verifyOtp(@Valid @RequestBody OtpRequest request) {
        return ResponseEntity.ok(otpService.verify(request.email(), request.otp(), request.purpose()));
    }
}
