package org.pario.npv.exception;

/*
 * Created by Temire - 22/03/2024 (10:25)
 */

public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String message) {
        super(message);
    }
}