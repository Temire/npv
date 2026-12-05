package org.pario.npv.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.response.NotificationResponse;
import org.pario.npv.config.OtpProperties;
import org.pario.npv.exception.InvalidNotificationRequestException;
import org.pario.npv.exception.OtpVerificationException;
import org.pario.npv.model.OneTimePasscode;
import org.pario.npv.repo.OneTimePasscodes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

/**
 * Owns one-time passcode issuance and verification for the whole platform.
 * Codes are stored only as an HMAC, expire, are single use, are rate limited on
 * resend and are capped on verification attempts.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private static final String DEFAULT_PURPOSE = "DEFAULT";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final OneTimePasscodes passcodes;
    private final EmailNotificationService emailService;
    private final OtpProperties properties;
    private final SecureRandom random = new SecureRandom();

    /**
     * Issues a passcode and emails it. Within the resend interval the existing
     * passcode is left in place and no second email is sent, so a repeated
     * request neither invalidates the code the recipient already has nor lets
     * the endpoint be used to flood an inbox.
     */
    @Transactional
    public NotificationResponse issue(String email, String purpose) {
        var recipient = normalize(email);
        var scope = scope(purpose);
        var now = Instant.now();
        var existing = passcodes.lockByEmailAndPurpose(recipient, scope);

        if (existing.isPresent() && !existing.get().isConsumed()
            && existing.get().getExpiresAt().isAfter(now)
            && existing.get().getSentAt().plus(properties.resendInterval()).isAfter(now)) {
            var live = existing.get();
            log.info("Passcode for purpose {} was requested again inside the resend interval; not resending", scope);
            return new NotificationResponse("Verification code already sent",
                    secondsBetween(now, live.getExpiresAt()),
                    secondsBetween(now, live.getSentAt().plus(properties.resendInterval())));
        }

        var code = generateCode();
        var passcode = existing.orElseGet(OneTimePasscode::new);
        passcode.setEmail(recipient);
        passcode.setPurpose(scope);
        passcode.setCodeHash(hash(code));
        passcode.setSentAt(now);
        passcode.setExpiresAt(now.plus(properties.timeToLive()));
        passcode.setAttempts(0);
        passcode.setConsumed(false);
        passcodes.save(passcode);

        emailService.send(recipient, properties.subject(),
                properties.body().formatted(code, properties.timeToLive().toMinutes()));

        return new NotificationResponse("Verification code sent",
                properties.timeToLive().toSeconds(), properties.resendInterval().toSeconds());
    }

    /**
     * Verifies a passcode and consumes it on success. Every failure mode
     * reports the same message, and each call that reaches the comparison
     * burns an attempt even when it fails.
     */
    @Transactional(noRollbackFor = OtpVerificationException.class)
    public NotificationResponse verify(String email, String code, String purpose) {
        var recipient = normalize(email);
        if (!StringUtils.hasText(code)) {
            throw new OtpVerificationException();
        }
        var passcode = passcodes.lockByEmailAndPurpose(recipient, scope(purpose))
                .orElseThrow(OtpVerificationException::new);

        if (passcode.isConsumed()
            || !passcode.getExpiresAt().isAfter(Instant.now())
            || passcode.getAttempts() >= properties.maxAttempts()) {
            throw new OtpVerificationException();
        }

        passcode.setAttempts(passcode.getAttempts() + 1);
        passcodes.saveAndFlush(passcode);

        if (!matches(code.trim(), passcode.getCodeHash())) {
            throw new OtpVerificationException();
        }

        passcode.setConsumed(true);
        passcode.setCodeHash(hash(generateCode()));
        passcodes.save(passcode);
        return NotificationResponse.of("Verification successful");
    }

    /** Removes passcodes that expired more than a day ago. */
    @Transactional
    public int purgeExpired() {
        return passcodes.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(1)));
    }

    private String generateCode() {
        var bound = (int) Math.pow(10, properties.length());
        return String.format("%0" + properties.length() + "d", random.nextInt(bound));
    }

    private boolean matches(String code, String storedHash) {
        return MessageDigest.isEqual(hash(code).getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8));
    }

    private String hash(String code) {
        try {
            var mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return Base64.getEncoder().encodeToString(mac.doFinal(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Unable to hash passcode", e);
        }
    }

    private String normalize(String email) {
        if (!StringUtils.hasText(email)) {
            throw new InvalidNotificationRequestException("email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String scope(String purpose) {
        return StringUtils.hasText(purpose) ? purpose.trim().toUpperCase(Locale.ROOT) : DEFAULT_PURPOSE;
    }

    private long secondsBetween(Instant from, Instant to) {
        return Math.max(0, Duration.between(from, to).toSeconds());
    }
}
