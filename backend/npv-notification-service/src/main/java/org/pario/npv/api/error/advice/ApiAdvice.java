package org.pario.npv.api.error.advice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.error.response.Error;
import org.pario.npv.api.error.response.Response;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.InvalidNotificationRequestException;
import org.pario.npv.exception.OtpVerificationException;
import org.pario.npv.exception.UnauthorizedUserException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.security.auth.login.AccountNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Created by Temire.Emmanuel 20/04/2023 - 1:46 pm
 **/
@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class ApiAdvice {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleValidationException(MethodArgumentNotValidException e) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        BindingResult result = e.getBindingResult();
        List<FieldError> errorList = result.getFieldErrors();

        List<Error> errors = new ArrayList<>();
        for (FieldError fieldError : errorList) {
            errors.add(new Error(fieldError.getField(), fieldError.getDefaultMessage()));
        }
        Response response = new Response(String.valueOf(status.value()), status.getReasonPhrase(), errors);
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(AccountNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ResponseEntity<Response> handleAccountNotFoundException(AccountNotFoundException e) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getMessage()));
        Response response = new Response(String.valueOf(status.value()), e.getLocalizedMessage(), errorList);
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleIllegalArgumentException(IllegalArgumentException e) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getMessage()));
        Response response = new Response(String.valueOf(status.value()), e.getLocalizedMessage(), errorList);
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(ApplicationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleApplicationException(ApplicationException e) {
        HttpStatus status = HttpStatus.BAD_REQUEST;
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getMessage()));
        Response response = new Response(String.valueOf(status.value()), e.getLocalizedMessage(), errorList);
        return ResponseEntity.status(status).body(response);
    }


    @ExceptionHandler(Throwable.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ResponseEntity<Response> handleThrowableException(Throwable e) {
        log.error(e.getMessage(), e);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.INTERNAL_SERVER_ERROR.value()), e.getMessage(), errorList);
        return ResponseEntity.internalServerError().body(response);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(code = HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ResponseEntity<Response> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
        log.error(e.getMessage(), e);
        String unsupported = "Unsupported content type: " + e.getContentType();
        String supported = "Supported content types: " + MediaType.toString(e.getSupportedMediaTypes());
        String message = unsupported + ". " + supported;
        HttpStatus status = HttpStatus.UNSUPPORTED_MEDIA_TYPE;
        Response response = new Response(String.valueOf(status.value()), message, null);
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(UnauthorizedUserException.class)
    @ResponseStatus(code = HttpStatus.UNAUTHORIZED)
    public ResponseEntity<Response> handleUserUnauthorizedException(UnauthorizedUserException e) {
        log.error(e.getMessage(), e);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.UNAUTHORIZED.value()), e.getMessage(), errorList);
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(OtpVerificationException.class)
    @ResponseStatus(code = HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleOtpVerification(OtpVerificationException ex) {
        log.warn("Passcode verification rejected");
        HttpStatus status = HttpStatus.BAD_REQUEST;
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", ex.getMessage()));
        Response response = new Response(String.valueOf(status.value()), ex.getMessage(), errorList);
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(InvalidNotificationRequestException.class)
    @ResponseStatus(code = HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleInvalidNotificationRequest(
            InvalidNotificationRequestException ex) {
        log.error(ex.getMessage(), ex);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", ex.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.BAD_REQUEST.value()), ex.getMessage(), errorList);
        HttpStatus status = HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(response);
    }

}
