package org.pario.npv.exceptions;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleSecurityException(Exception exception) {
        if (exception instanceof org.springframework.web.server.ResponseStatusException response) {
            return ProblemDetail.forStatusAndDetail(response.getStatusCode(), response.getReason());
        }
        if (exception instanceof SessionEndedException ended) {
            // A finished session is an expected outcome of the timeout policy, not a
            // fault: it must read as "authenticate again", so 401 and not 403, and it
            // is logged as one line rather than a stack trace because every signed-in
            // browser produces one eventually.
            ProblemDetail sessionDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(401), ended.getMessage());
            sessionDetail.setProperty("description", "The session has ended and cannot be renewed");
            sessionDetail.setProperty("reason", ended.getReason().name());

            return sessionDetail;
        }

        if (exception instanceof org.springframework.dao.DataIntegrityViolationException) {
            // Unique e-mail: an existing account is a conflict for the caller to report,
            // not a server fault. Deliberately no constraint detail in the response.
            ProblemDetail conflict = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(409),
                    "An account with this e-mail already exists");
            conflict.setProperty("description", "Duplicate account");
            return conflict;
        }

        ProblemDetail errorDetail = null;

        // TODO send this stack trace to an observability tool
        exception.printStackTrace();

        if (exception instanceof BadCredentialsException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(401), exception.getMessage());
            errorDetail.setProperty("description", "The username or password is incorrect");

            return errorDetail;
        }

        if (exception instanceof AccountStatusException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(403), exception.getMessage());
            errorDetail.setProperty("description", "The account is locked");
        }

        if (exception instanceof AccessDeniedException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(403), exception.getMessage());
            errorDetail.setProperty("description", "You are not authorized to access this resource");
        }

        if (exception instanceof SignatureException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(403), exception.getMessage());
            errorDetail.setProperty("description", "The JWT signature is invalid");
        }

        if (exception instanceof ExpiredJwtException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(403), exception.getMessage());
            errorDetail.setProperty("description", "The JWT token has expired");
        }

        if (exception instanceof UsernameNotFoundException) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(401), exception.getMessage());
            errorDetail.setProperty("description", "The usernamenot found/deleted/inactive");

            return errorDetail;
        }


        if (errorDetail == null) {
            errorDetail = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(500), exception.getMessage());
            errorDetail.setProperty("description", "Unknown internal server error.");
        }

        return errorDetail;
    }


}
