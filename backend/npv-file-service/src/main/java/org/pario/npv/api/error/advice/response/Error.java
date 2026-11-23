package org.pario.npv.api.error.advice.response;

import lombok.Value;

/*
 * Created by Temire - 25/03/2024 (03:05)
 */
@Value
public class Error {
    /**
     * field name
     */
    String fieldName;
    /**
     * error message
     */
    String message;

    public Error(String fieldName, String message) {
        this.fieldName = fieldName;
        this.message = message;
    }
}
