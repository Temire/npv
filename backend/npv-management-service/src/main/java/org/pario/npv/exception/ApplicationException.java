package org.pario.npv.exception;

import lombok.Getter;

/*
 * Created by Temire - 01/04/2024 (21:08)
 */
@Getter
public class ApplicationException extends RuntimeException {
    private final String responseCode;
    private final int httpStatus;

    public ApplicationException(Throwable cause, String responseCode, int httpStatus) {
        super(cause);
        this.responseCode = responseCode;
        this.httpStatus = httpStatus;
    }

    public ApplicationException(String message, String responseCode, int httpStatus) {
        super(message);
        this.responseCode = responseCode;
        this.httpStatus = httpStatus;
    }

    public ApplicationException(String message) {
        super(message);
        this.responseCode = "400";
        this.httpStatus = 400;
    }

    public ApplicationException(String message, int httpStatus) {
        super(message);
        this.responseCode = "400";
        this.httpStatus = httpStatus;
    }
}

