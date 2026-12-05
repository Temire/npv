package org.pario.npv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Passcode policy for the notification service. All values are environment
 * configurable under {@code notification.otp}.
 */
@ConfigurationProperties(prefix = "notification.otp")
public record OtpProperties(String secret,
                            Integer length,
                            Duration timeToLive,
                            Duration resendInterval,
                            Integer maxAttempts,
                            String subject,
                            String body) {

    public OtpProperties {
        length = length == null ? 6 : length;
        timeToLive = timeToLive == null ? Duration.ofMinutes(10) : timeToLive;
        resendInterval = resendInterval == null ? Duration.ofSeconds(60) : resendInterval;
        maxAttempts = maxAttempts == null ? 5 : maxAttempts;
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("notification.otp.secret must be configured");
        }
        if (length < 4 || length > 9) {
            throw new IllegalStateException("notification.otp.length must be between 4 and 9");
        }
        if (timeToLive.isZero() || timeToLive.isNegative()) {
            throw new IllegalStateException("notification.otp.time-to-live must be positive");
        }
        if (resendInterval.isNegative()) {
            throw new IllegalStateException("notification.otp.resend-interval must not be negative");
        }
        if (maxAttempts < 1) {
            throw new IllegalStateException("notification.otp.max-attempts must be at least 1");
        }
    }
}
