package org.pario.npv.exception;

/*
 * Created by Temire - 22/03/2024 (17:16)
 */

public class UserUnauthorizedException  extends RuntimeException {
    public UserUnauthorizedException(String message) {
        super(message);
    }
}