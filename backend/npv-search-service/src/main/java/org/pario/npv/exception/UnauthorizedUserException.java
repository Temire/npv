package org.pario.npv.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/*
 * Created by Temire - 15/05/2024 (15:10)
 */

/**
 * Failed authentication. Mapped to 401 here because this service has no {@code @ExceptionHandler}
 * advice: without the mapping, {@code JwtAuthenticationFilter} hands it to a resolver that
 * cannot resolve it, and the client receives an empty HTTP 200 for a bad or expired token.
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class UnauthorizedUserException extends RuntimeException {
    public UnauthorizedUserException(String message) {
        super(message);
    }
}
