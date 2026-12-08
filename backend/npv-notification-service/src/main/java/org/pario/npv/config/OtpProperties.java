package org.pario.npv.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Passcode policy for the notification service. All values are environment
 * configurable under {@code notification.otp}.
 *
 * <p><b>Why the pepper is versioned rather than replaced.</b> A passcode is
 * stored only as an HMAC under this pepper, so replacing it makes every passcode
 * already emailed unverifiable - and the holder cannot tell the difference
 * between "the rotation happened a second ago" and "you typed it wrong". They
 * are locked out of a password reset with a code that looks correct. Unlike the
 * download-link secret, a reload grace window would mean trying both peppers on
 * every attempt, which keeps a retired pepper live indefinitely.
 *
 * <p>Instead each stored passcode records the id of the pepper that hashed it
 * ({@code OneTimePasscode.keyId}) and is verified under that one. A rotation adds
 * a pepper and points new issuance at it; codes already sent keep working until
 * they expire, which is at most {@code time-to-live}. That makes this the one
 * key of the four with a naturally short retirement: once the longest-lived
 * passcode has expired, the old pepper can be dropped.
 *
 * <p>Peppers are ordinary Spring properties, so any provider can supply them
 * through the config-tree directory (see infra/secrets/README.md):
 *
 * <pre>
 *   notification.otp.secrets.v1          &lt;- the pepper in use today
 *   notification.otp.secrets.v2          &lt;- added at the first rotation
 *   notification.otp.active-secret-id = v2
 * </pre>
 *
 * <p>With no keyring configured the single {@code notification.otp.secret} is
 * used under {@code legacy-secret-id} (default {@code v1}), which is also the
 * default active id, and rows written before versioning have no recorded id and
 * are verified under exactly that pepper. So deploying this changes nothing.
 */
@ConfigurationProperties(prefix = "notification.otp")
public record OtpProperties(String secret,
                            Map<String, String> secrets,
                            String activeSecretId,
                            String legacySecretId,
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
        secret = secret == null ? "" : secret;
        secrets = secrets == null ? Map.of() : Map.copyOf(secrets);
        legacySecretId = legacySecretId == null || legacySecretId.isBlank() ? "v1" : legacySecretId.trim();
        activeSecretId = activeSecretId == null || activeSecretId.isBlank()
                ? legacySecretId
                : activeSecretId.trim();

        // Refuse to start without the pepper that new passcodes would be hashed
        // under. Starting anyway would issue codes nobody can verify.
        if (pepper(secret, secrets, legacySecretId, activeSecretId) == null) {
            throw new IllegalStateException(
                    "No OTP pepper is configured under the active id '" + activeSecretId
                            + "'; set notification.otp.secret or notification.otp.secrets." + activeSecretId);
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

    /** The id new passcodes are hashed under, and recorded against. */
    public String resolveActiveId() {
        return activeSecretId;
    }

    /** The id a passcode row with no recorded id is verified under. */
    public String resolveLegacyId() {
        return legacySecretId;
    }

    /**
     * The pepper for one id, or null when this deployment does not hold it.
     *
     * @param keyId the id recorded on a passcode row; blank or null means a row
     *              written before versioning, which is the legacy pepper
     */
    public String pepperFor(String keyId) {
        String id = keyId == null || keyId.isBlank() ? legacySecretId : keyId.trim();
        return pepper(secret, secrets, legacySecretId, id);
    }

    /**
     * Static so the canonical constructor can validate before the instance
     * exists. An explicit keyring entry wins over the single legacy pepper under
     * the same id, so a deployment can move from one to the other with no gap.
     */
    private static String pepper(String legacy, Map<String, String> keyring, String legacyId, String wanted) {
        Map<String, String> resolved = new LinkedHashMap<>();
        if (legacy != null && !legacy.isBlank()) {
            resolved.put(legacyId, legacy);
        }
        keyring.forEach((id, value) -> {
            if (id != null && !id.isBlank() && value != null && !value.isBlank()) {
                resolved.put(id.trim(), value);
            }
        });
        String found = resolved.get(wanted);
        return found == null || found.isBlank() ? null : found;
    }
}
