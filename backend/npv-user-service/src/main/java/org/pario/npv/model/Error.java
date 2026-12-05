package org.pario.npv.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

/*
 * Created by Temire - 25/03/2024 (03:05)
 */
@Value
@Builder
@Jacksonized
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
