package org.pario.npv.api.error.advice;

import com.fasterxml.jackson.databind.JsonMappingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.pario.npv.api.error.response.Error;
import org.pario.npv.api.error.response.Response;
import org.pario.npv.exception.ApplicationException;
import org.pario.npv.exception.UserAlreadyExistsException;
import org.pario.npv.exception.UserNotFoundException;
import org.pario.npv.exception.UserUnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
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


    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(org.springframework.security.access.AccessDeniedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(java.util.Map.of("responseMessage", "You do not have permission to perform this action."));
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

    @ExceptionHandler(UserUnauthorizedException.class)
    @ResponseStatus(code = HttpStatus.UNAUTHORIZED)
    public ResponseEntity<Response> handleUserUnauthorizedException(UserUnauthorizedException e) {
        log.error(e.getMessage(), e);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.UNAUTHORIZED.value()), e.getMessage(), errorList);
        HttpStatus status = HttpStatus.UNAUTHORIZED;
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(code = HttpStatus.NOT_FOUND)
    public ResponseEntity<Response> handleUserNotFoundException(UserNotFoundException e) {
        log.error(e.getMessage(), e);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.NOT_FOUND.value()), e.getMessage(), errorList);
        HttpStatus status = HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    @ResponseStatus(code = HttpStatus.CONFLICT)
    public ResponseEntity<Response> handleUserAlreadyExistsException(UserAlreadyExistsException e) {
        log.error(e.getMessage(), e);
        List<Error> errorList = new ArrayList<>();
        errorList.add(new Error("Reason", e.getLocalizedMessage()));
        Response response = new Response(String.valueOf(HttpStatus.CONFLICT.value()), e.getMessage(), errorList);
        HttpStatus status = HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(code = HttpStatus.BAD_REQUEST)
    public ResponseEntity<Response> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.error(e.getMessage(), e);
        HttpStatus status = HttpStatus.BAD_REQUEST;
        List<Error> errorList = new ArrayList<>();
        if (e.getCause() instanceof JsonMappingException jme) {
            List<JsonMappingException.Reference> references = jme.getPath();
            for (JsonMappingException.Reference reference : references) {
                errorList.add(new Error(reference.getFieldName(), reference.getDescription()));
            }
        } else
            errorList.add(new Error("Reason", e.getMostSpecificCause().getLocalizedMessage()));

        Response response = new Response(String.valueOf(status.value()), e.getLocalizedMessage(), errorList);
        return ResponseEntity.status(status).body(response);
    }
}
