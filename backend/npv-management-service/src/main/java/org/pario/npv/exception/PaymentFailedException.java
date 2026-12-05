package org.pario.npv.exception;

/*
 * Created by Temire - 08/08/2024 (23:11)
 */

public class PaymentFailedException extends RuntimeException {

    public PaymentFailedException (String message){
        super(message);
    }
}
