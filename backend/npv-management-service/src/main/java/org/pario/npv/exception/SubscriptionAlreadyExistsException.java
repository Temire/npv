package org.pario.npv.exception;

/*
 * Created by Temire - 22/03/2024 (10:25)
 */

public class SubscriptionAlreadyExistsException extends RuntimeException {
    public SubscriptionAlreadyExistsException(String message) {
        super(message);
    }
}