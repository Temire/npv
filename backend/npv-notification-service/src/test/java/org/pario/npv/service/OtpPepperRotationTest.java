package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.config.OtpProperties;
import org.pario.npv.exception.OtpVerificationException;
import org.pario.npv.repo.OneTimePasscodes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

/**
 * Rotating the OTP pepper against the real database, with real HMACs.
 *
 * <p>The question these answer is the one that decides whether a pepper can ever
 * be changed in a running system: does a passcode that was emailed <em>before</em>
 * the rotation still verify <em>after</em> it? If not, every user mid-password-reset
 * is locked out by an operator action they cannot see, with a code that looks
 * perfectly correct.
 *
 * <p>Rotation is simulated the only honest way - two service instances holding
 * different pepper configuration over one shared database - because that is
 * exactly what a deployment does.
 *
 * <p>All peppers here are test values, not deployed material.
 */
@SpringBootTest
class OtpPepperRotationTest {

    private static final Pattern CODE = Pattern.compile("<strong>(\\d{6})</strong>");
    private static final String EMAIL = "owner@example.com";
    private static final String PURPOSE = "PASSWORD_RESET";

    private static final String PEPPER_V1 = "test-pepper-version-one";
    private static final String PEPPER_V2 = "test-pepper-version-two";

    @Autowired
    private OneTimePasscodes passcodes;
    @Autowired
    private TransactionTemplate transactions;

    private final EmailNotificationService email = mock(EmailNotificationService.class);

    @BeforeEach
    void clear() {
        transactions.executeWithoutResult(status -> passcodes.deleteAll());
        reset(email);
    }

    // ---------------------------------------------------------------- lifecycle

    @Test
    void aCodeEmailedBeforeARotationStillVerifiesAfterIt() {
        // Before the rotation: one pepper, no keyring. Today's configuration.
        OtpService before = service(PEPPER_V1, Map.of(), "");
        String code = issueAndCapture(before);

        assertThat(recordedKeyId()).isEqualTo("v1");

        // The rotation: a second pepper is added and made active, the first kept.
        OtpService after = service(PEPPER_V1, Map.of("v2", PEPPER_V2), "v2");

        assertThat(verifyWith(after, code).message()).isEqualTo("Verification successful");
    }

    @Test
    void aCodeIssuedAfterTheRotationIsRecordedAgainstTheNewPepperAndVerifies() {
        OtpService after = service(PEPPER_V1, Map.of("v2", PEPPER_V2), "v2");

        String code = issueAndCapture(after);

        assertThat(recordedKeyId()).isEqualTo("v2");
        assertThat(verifyWith(after, code).message()).isEqualTo("Verification successful");
    }

    @Test
    void onceTheOldPepperIsDroppedTheCodesItHashedNoLongerVerify() {
        OtpService before = service(PEPPER_V1, Map.of(), "");
        String code = issueAndCapture(before);

        // The end of the rotation, after one time-to-live has passed: the retired
        // pepper is removed. Codes it hashed must fail rather than be re-derived
        // under the current pepper.
        OtpService retired = service("", Map.of("v2", PEPPER_V2), "v2");

        assertThatThrownBy(() -> verifyWith(retired, code))
                .isInstanceOf(OtpVerificationException.class);
    }

    @Test
    void aRowWrittenBeforeVersioningHasNoRecordedPepperAndVerifiesUnderTheLegacyOne() {
        // The state of every existing row when this change deploys. If these
        // stopped verifying, the deployment itself would break password resets.
        OtpService before = service(PEPPER_V1, Map.of(), "");
        String code = issueAndCapture(before);

        transactions.executeWithoutResult(status -> {
            var row = passcodes.findAll().get(0);
            row.setKeyId(null);
            passcodes.save(row);
        });
        assertThat(recordedKeyId()).isNull();

        OtpService after = service(PEPPER_V1, Map.of("v2", PEPPER_V2), "v2");
        assertThat(verifyWith(after, code).message()).isEqualTo("Verification successful");
    }

    @Test
    void thePepperGenuinelyParticipatesInTheStoredHash() {
        // Guards against the whole mechanism being decorative: if the stored hash
        // did not depend on the pepper, every test above would pass for the wrong
        // reason.
        OtpService underV1 = service(PEPPER_V1, Map.of(), "");
        issueAndCapture(underV1);
        String hashUnderV1 = storedHash();

        clear();

        OtpService underV2 = service("", Map.of("v2", PEPPER_V2), "v2");
        issueAndCapture(underV2);

        assertThat(storedHash()).isNotEqualTo(hashUnderV1);
    }

    @Test
    void aWrongCodeIsStillRefusedAcrossARotation() {
        OtpService before = service(PEPPER_V1, Map.of(), "");
        issueAndCapture(before);

        OtpService after = service(PEPPER_V1, Map.of("v2", PEPPER_V2), "v2");

        assertThatThrownBy(() -> verifyWith(after, "000000"))
                .isInstanceOf(OtpVerificationException.class);
    }

    // ------------------------------------------------------------- configuration

    @Test
    void startUpRefusesWhenTheActivePepperIsNotConfigured() {
        // Starting anyway would issue codes that nobody, including this service,
        // could ever verify.
        assertThatThrownBy(() -> properties(PEPPER_V1, Map.of(), "v7"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("v7")
                // Named, never valued.
                .hasMessageNotContaining(PEPPER_V1);
    }

    @Test
    void withNoKeyringConfiguredBehaviourIsExactlyWhatItWasBefore() {
        OtpProperties single = properties(PEPPER_V1, Map.of(), "");

        assertThat(single.resolveActiveId()).isEqualTo("v1");
        assertThat(single.pepperFor(null)).isEqualTo(PEPPER_V1);
        assertThat(single.pepperFor("v1")).isEqualTo(PEPPER_V1);
        assertThat(single.pepperFor("v2")).isNull();
    }

    // ------------------------------------------------------------------ helpers

    private OtpService service(String legacyPepper, Map<String, String> keyring, String activeId) {
        return new OtpService(passcodes, email, properties(legacyPepper, keyring, activeId));
    }

    private OtpProperties properties(String legacyPepper, Map<String, String> keyring, String activeId) {
        return new OtpProperties(
                legacyPepper,
                keyring,
                activeId,
                "v1",
                6,
                Duration.ofMinutes(10),
                // No resend suppression, so a reissue in a test is not silently skipped.
                Duration.ZERO,
                5,
                "Your verification code",
                "<html><body><p>Your code is <strong>%1$s</strong>, valid for %2$s minutes.</p></body></html>");
    }

    /** Issues through the given service and reads the code out of the email. */
    private String issueAndCapture(OtpService service) {
        transactions.executeWithoutResult(status -> service.issue(EMAIL, PURPOSE));
        var body = ArgumentCaptor.forClass(String.class);
        verify(email).send(eq(EMAIL), any(), body.capture());
        Matcher matcher = CODE.matcher(body.getValue());
        assertThat(matcher.find()).as("passcode present in email body").isTrue();
        reset(email);
        return matcher.group(1);
    }

    private org.pario.npv.api.response.NotificationResponse verifyWith(OtpService service, String code) {
        return transactions.execute(status -> service.verify(EMAIL, code, PURPOSE));
    }

    private String recordedKeyId() {
        return transactions.execute(status -> passcodes.findAll().get(0).getKeyId());
    }

    private String storedHash() {
        return transactions.execute(status -> passcodes.findAll().get(0).getCodeHash());
    }
}
