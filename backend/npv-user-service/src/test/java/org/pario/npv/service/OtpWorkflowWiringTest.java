package org.pario.npv.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.pario.npv.api.user.RecoveryApi;
import org.pario.npv.api.user.request.ChangePasswordRequest;
import org.pario.npv.client.auth.AccessClient;
import org.pario.npv.client.notification.NotificationClient;
import org.pario.npv.client.notification.request.EMail;
import org.pario.npv.exception.UserUnauthorizedException;
import org.pario.npv.model.AdminUser;
import org.pario.npv.model.User;
import org.pario.npv.model.enums.ChangeEvent;
import org.pario.npv.repo.AdminUsers;
import org.pario.npv.repo.Users;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The forgotten-password flow must not write a password without proof that the
 * emailed code was verified. These tests pin that gate, plus the two defects
 * that were present before it: VERIFY_OTP re-sent instead of verifying, and the
 * credential-store update carried no account identifier.
 */
class OtpWorkflowWiringTest {

    private static final String EMAIL = "owner@example.com";
    private static final UUID CHALLENGE = UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final String PROOF = "proof-token-value";

    private NotificationClient notifications;
    private AccessClient access;
    private Users users;
    private AdminUsers admins;
    private UserService service;

    @BeforeEach
    void setUp() {
        users = mock(Users.class);
        admins = mock(AdminUsers.class);
        access = mock(AccessClient.class);
        notifications = mock(NotificationClient.class);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(User.builder().email(EMAIL).build()));
        when(admins.findByEmail(EMAIL)).thenReturn(Optional.empty());

        service = new UserService(users, admins, access, notifications);
        ReflectionTestUtils.setField(service, "passwordResetSubject", "Password Reset Request");
        ReflectionTestUtils.setField(service, "passwordResetBody", "Reset here: %s");
        ReflectionTestUtils.setField(service, "passwordChangeNotificationSubject", "Password changed");
        ReflectionTestUtils.setField(service, "passwordChangeNotificationBody", "Your password was changed.");
        ReflectionTestUtils.setField(service, "otpPageLink", "https://example.test/otp");
    }

    private ChangePasswordRequest request(ChangeEvent event, String otp, UUID challengeId, String resetToken,
                                          String newPassword) {
        return new ChangePasswordRequest(EMAIL, otp, null, newPassword, event, challengeId, resetToken);
    }

    @Test
    void sendOtpRequestsARecoveryChallengeForThatAccount() {
        when(access.requestRecovery(any())).thenReturn(new RecoveryApi.Challenge(CHALLENGE, 600, 60));

        var response = service.changePassword(request(ChangeEvent.SEND_OTP, null, null, null, null));

        ArgumentCaptor<RecoveryApi.Request> issued = ArgumentCaptor.forClass(RecoveryApi.Request.class);
        verify(access).requestRecovery(issued.capture());
        assertEquals(EMAIL, issued.getValue().email());
        assertEquals(CHALLENGE, response.getBody().challengeId());
        assertEquals(600, response.getBody().expiresIn());
        assertNull(response.getBody().resetToken(), "no proof is handed out before the code is verified");
        verify(access, never()).verifyRecovery(any());
        verify(users, never()).save(any());
    }

    @Test
    void sendOtpAlsoEmailsTheResetLink() {
        when(access.requestRecovery(any())).thenReturn(new RecoveryApi.Challenge(CHALLENGE, 600, 60));

        service.changePassword(request(ChangeEvent.SEND_OTP, null, null, null, null));

        ArgumentCaptor<EMail> mail = ArgumentCaptor.forClass(EMail.class);
        verify(notifications).email(mail.capture());
        assertEquals(EMAIL, mail.getValue().getToEmail());
        assertEquals("Reset here: https://example.test/otp", mail.getValue().getMessage());
    }

    @Test
    void verifyOtpVerifiesTheCodeInsteadOfSendingAnotherOne() {
        when(access.verifyRecovery(any())).thenReturn(new RecoveryApi.Proof(PROOF));

        var response = service.changePassword(request(ChangeEvent.VERIFY_OTP, "123456", CHALLENGE, null, null));

        ArgumentCaptor<RecoveryApi.Verify> checked = ArgumentCaptor.forClass(RecoveryApi.Verify.class);
        verify(access).verifyRecovery(checked.capture());
        assertEquals(CHALLENGE, checked.getValue().challengeId(), "verification is scoped to the issued challenge");
        assertEquals("123456", checked.getValue().code());
        assertEquals(PROOF, response.getBody().resetToken());
        verify(access, never()).requestRecovery(any());
        verify(users, never()).save(any());
    }

    @Test
    void changePasswordIsRefusedWithoutAVerifiedProof() {
        assertThrows(UserUnauthorizedException.class, () ->
                service.changePassword(request(ChangeEvent.CHANGE_PASSWORD, null, null, null, "brand-new-secret")));

        verify(access, never()).resetPassword(any());
        verify(users, never()).save(any());
        verify(notifications, never()).email(any());
    }

    @Test
    void changePasswordIsRefusedWhenTheProofIsMissingForAKnownChallenge() {
        assertThrows(UserUnauthorizedException.class, () ->
                service.changePassword(request(ChangeEvent.CHANGE_PASSWORD, null, CHALLENGE, "   ", "brand-new-secret")));

        verify(access, never()).resetPassword(any());
        verify(users, never()).save(any());
    }

    @Test
    void changePasswordResetsThroughTheCredentialStoreAndStoresTheHashedPassword() {
        when(access.resetPassword(any())).thenReturn(new RecoveryApi.ResetResult(EMAIL));

        var response = service.changePassword(
                request(ChangeEvent.CHANGE_PASSWORD, null, CHALLENGE, PROOF, "brand-new-secret"));

        ArgumentCaptor<RecoveryApi.Reset> reset = ArgumentCaptor.forClass(RecoveryApi.Reset.class);
        verify(access).resetPassword(reset.capture());
        assertEquals(CHALLENGE, reset.getValue().challengeId());
        assertEquals(PROOF, reset.getValue().resetToken());
        assertEquals("brand-new-secret", reset.getValue().newPassword());
        assertEquals(EMAIL, response.getBody().email());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertNotEquals("brand-new-secret", saved.getValue().getPassword(), "the password is never stored as given");
        assertTrue(new BCryptPasswordEncoder().matches("brand-new-secret", saved.getValue().getPassword()));
    }

    @Test
    void changePasswordUsesTheAccountFromTheProofRatherThanTheSubmittedAddress() {
        var verified = "someone.else@example.com";
        when(access.resetPassword(any())).thenReturn(new RecoveryApi.ResetResult(verified));
        when(users.findByEmail(verified)).thenReturn(Optional.empty());
        when(admins.findByEmail(verified))
                .thenReturn(Optional.of(AdminUser.builder().email(verified).build()));

        var response = service.changePassword(
                request(ChangeEvent.CHANGE_PASSWORD, null, CHALLENGE, PROOF, "brand-new-secret"));

        // The request named EMAIL; only the account the proof identifies is touched.
        assertEquals(verified, response.getBody().email());
        verify(users, never()).save(any());
        ArgumentCaptor<AdminUser> saved = ArgumentCaptor.forClass(AdminUser.class);
        verify(admins).save(saved.capture());
        assertEquals(verified, saved.getValue().getEmail());
    }

    @Test
    void changePasswordNotifiesTheVerifiedAccount() {
        when(access.resetPassword(any())).thenReturn(new RecoveryApi.ResetResult(EMAIL));

        service.changePassword(request(ChangeEvent.CHANGE_PASSWORD, null, CHALLENGE, PROOF, "brand-new-secret"));

        ArgumentCaptor<EMail> mail = ArgumentCaptor.forClass(EMail.class);
        verify(notifications).email(mail.capture());
        assertEquals(EMAIL, mail.getValue().getToEmail());
        assertEquals("Password changed", mail.getValue().getSubject());
    }
}
