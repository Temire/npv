package org.pario.cdn.exception;

/*
 * Created by Temire - 15/05/2024 (15:10)
 */

public class UnauthorizedUserException extends RuntimeException {
    public UnauthorizedUserException(String message) {
        super(message);
    }
}
