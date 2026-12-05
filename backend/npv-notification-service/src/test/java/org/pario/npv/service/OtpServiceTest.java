package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.exception.OtpVerificationException;
import org.pario.npv.repo.OneTimePasscodes;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

@SpringBootTest
class OtpServiceTest {

    private static final Pattern CODE = Pattern.compile("<strong>(\\d{6})</strong>");
    private static final String EMAIL = "owner@example.com";

    @Autowired
    private OtpService otpService;
    @Autowired
    private OneTimePasscodes passcodes;
    @Autowired
    private TransactionTemplate transactions;

    @MockitoBean
    private EmailNotificationService emailService;

    @BeforeEach
    void clear() {
        passcodes.deleteAll();
        reset(emailService);
    }

    private String issueAndCapture(String email, String purpose) {
        otpService.issue(email, purpose);
        var body = ArgumentCaptor.forClass(String.class);
        verify(emailService).send(eq(email.trim().toLowerCase()), any(), body.capture());
        Matcher matcher = CODE.matcher(body.getValue());
        assertThat(matcher.find()).as("passcode present in email body").isTrue();
        return matcher.group(1);
    }

    @Test
    void issuesSixDigitCodeAndStoresOnlyItsHash() {
        var code = issueAndCapture(EMAIL, "PASSWORD_RESET");

        assertThat(code).hasSize(6);
        var stored = passcodes.findAll();
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getCodeHash()).isNotEqualTo(code).doesNotContain(code);
        assertThat(stored.get(0).getEmail()).isEqualTo(EMAIL);
        assertThat(stored.get(0).getPurpose()).isEqualTo("PASSWORD_RESET");
        assertThat(stored.get(0).isConsumed()).isFalse();
    }

    @Test
    void verifiesCorrectCodeOnceAndRejectsReuse() {
        var code = issueAndCapture(EMAIL, "PASSWORD_RESET");

        var result = otpService.verify(EMAIL, code, "PASSWORD_RESET");
        assertThat(result.message()).isEqualTo("Verification successful");
        assertThat(passcodes.findAll().get(0).isConsumed()).isTrue();

        assertThatThrownBy(() -> otpService.verify(EMAIL, code, "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
    }

    @Test
    void rejectsWrongCodeAndBurnsAttemptsUntilLockout() {
        var code = issueAndCapture(EMAIL, "PASSWORD_RESET");
        var wrong = code.equals("000000") ? "111111" : "000000";

        for (int attempt = 0; attempt < 3; attempt++) {
            assertThatThrownBy(() -> otpService.verify(EMAIL, wrong, "PASSWORD_RESET"))
                    .isInstanceOf(OtpVerificationException.class);
        }
        assertThat(passcodes.findAll().get(0).getAttempts()).isEqualTo(3);

        // The real code is no longer accepted once the attempt budget is spent.
        assertThatThrownBy(() -> otpService.verify(EMAIL, code, "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
    }

    @Test
    void rejectsExpiredCode() {
        var code = issueAndCapture(EMAIL, "PASSWORD_RESET");

        transactions.executeWithoutResult(status -> {
            var passcode = passcodes.findAll().get(0);
            passcode.setExpiresAt(Instant.now().minusSeconds(1));
            passcodes.save(passcode);
        });

        assertThatThrownBy(() -> otpService.verify(EMAIL, code, "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
    }

    @Test
    void rejectsBlankAndUnknownCodes() {
        assertThatThrownBy(() -> otpService.verify(EMAIL, "", "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
        assertThatThrownBy(() -> otpService.verify(EMAIL, null, "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
        assertThatThrownBy(() -> otpService.verify(EMAIL, "123456", "PASSWORD_RESET"))
                .isInstanceOf(OtpVerificationException.class);
    }

    @Test
    void doesNotResendOrInvalidateInsideResendInterval() {
        var code = issueAndCapture(EMAIL, "PASSWORD_RESET");
        reset(emailService);

        var second = otpService.issue(EMAIL, "PASSWORD_RESET");

        verify(emailService, never()).send(any(), any(), any());
        assertThat(second.message()).isEqualTo("Verification code already sent");
        assertThat(second.expiresInSeconds()).isNotNull().isPositive();
        assertThat(passcodes.findAll()).hasSize(1);
        // The code the recipient already holds still works.
        assertThat(otpService.verify(EMAIL, code, "PASSWORD_RESET").message())
                .isEqualTo("Verification successful");
    }

    @Test
    void reissuesAfterTheCodeIsConsumed() {
        var first = issueAndCapture(EMAIL, "PASSWORD_RESET");
        otpService.verify(EMAIL, first, "PASSWORD_RESET");
        reset(emailService);

        var second = issueAndCapture(EMAIL, "PASSWORD_RESET");

        assertThat(second).isNotBlank();
        assertThat(passcodes.findAll()).hasSize(1);
        assertThat(passcodes.findAll().get(0).isConsumed()).isFalse();
        assertThat(otpService.verify(EMAIL, second, "PASSWORD_RESET").message())
                .isEqualTo("Verification successful");
    }

    @Test
    void scopesCodesByPurpose() {
        var resetCode = issueAndCapture(EMAIL, "PASSWORD_RESET");
        reset(emailService);
        var loginCode = issueAndCapture(EMAIL, "LOGIN");

        assertThat(passcodes.findAll()).hasSize(2);
        assertThatThrownBy(() -> otpService.verify(EMAIL, resetCode, "LOGIN"))
                .isInstanceOf(OtpVerificationException.class);
        assertThat(otpService.verify(EMAIL, loginCode, "LOGIN").message())
                .isEqualTo("Verification successful");
        assertThat(otpService.verify(EMAIL, resetCode, "PASSWORD_RESET").message())
                .isEqualTo("Verification successful");
    }

    @Test
    void treatsRecipientAddressCaseInsensitively() {
        var code = issueAndCapture("Owner@Example.COM", "PASSWORD_RESET");

        assertThat(otpService.verify("owner@example.com", code, "PASSWORD_RESET").message())
                .isEqualTo("Verification successful");
    }

    @Test
    void defaultsThePurposeWhenNotSupplied() {
        var code = issueAndCapture(EMAIL, null);

        assertThat(passcodes.findAll().get(0).getPurpose()).isEqualTo("DEFAULT");
        assertThat(otpService.verify(EMAIL, code, "  ").message()).isEqualTo("Verification successful");
    }

    @Test
    @Transactional
    void purgesLongExpiredCodes() {
        otpService.issue(EMAIL, "PASSWORD_RESET");
        var passcode = passcodes.findAll().get(0);
        passcode.setExpiresAt(Instant.now().minusSeconds(60 * 60 * 48));
        passcodes.saveAndFlush(passcode);

        assertThat(otpService.purgeExpired()).isEqualTo(1);
    }
}
