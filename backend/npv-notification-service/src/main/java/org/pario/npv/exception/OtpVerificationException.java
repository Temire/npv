package org.pario.npv.exception;

/**
 * Raised when a passcode is missing, expired, already used, out of attempts or
 * simply wrong. The message is deliberately identical in every case so callers
 * cannot distinguish "no such code" from "wrong code".
 */
public class OtpVerificationException extends RuntimeException {

    public static final String REASON =
            "The verification code is invalid or has expired. Request a new code.";

    public OtpVerificationException() {
        super(REASON);
    }
}
