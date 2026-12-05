package org.pario.npv.api.user.response;

import org.pario.npv.api.user.RecoveryApi;

import java.util.UUID;

/**
 * Reply for the staged change-password flow. Each step fills only its own
 * fields: SEND_OTP returns the challenge, VERIFY_OTP returns the single-use
 * proof, and CHANGE_PASSWORD confirms the account that was reset.
 */
public record ChangePasswordResponse(UUID challengeId,
                                     Integer expiresIn,
                                     Integer resendAfter,
                                     String resetToken,
                                     String email) {

    public static ChangePasswordResponse challenge(RecoveryApi.Challenge challenge) {
        return new ChangePasswordResponse(challenge.challengeId(), challenge.expiresIn(),
                challenge.resendAfter(), null, null);
    }

    public static ChangePasswordResponse verified(String resetToken) {
        return new ChangePasswordResponse(null, null, null, resetToken, null);
    }

    public static ChangePasswordResponse changed(String email) {
        return new ChangePasswordResponse(null, null, null, null, email);
    }
}
