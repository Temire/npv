package org.pario.npv.exception;

/*
 * Created by Temire - 22/03/2024 (17:16)
 */

public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}