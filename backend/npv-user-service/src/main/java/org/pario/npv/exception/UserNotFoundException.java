package org.pario.npv.exception;

/*
 * Created by Temire - 22/03/2024 (10:41)
 */

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(String message) {
        super(message);
    }
}
