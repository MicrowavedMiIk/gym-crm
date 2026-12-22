package com.gymcrm.api.error;

import com.gymcrm.exception.AccessDeniedException;
import com.gymcrm.exception.AuthenticationException;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.StateConflictException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"gym-crm\"");
        return respond(HttpStatus.UNAUTHORIZED, ex.getMessage(), request, headers);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, ex.getMessage(), request, new HttpHeaders());
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(EntityNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), request, new HttpHeaders());
    }

    @ExceptionHandler(StateConflictException.class)
    public ResponseEntity<ApiError> handleConflict(StateConflictException ex, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), request, new HttpHeaders());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleBadRequest(IllegalArgumentException ex, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), request, new HttpHeaders());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error while handling {} {}", request.getMethod(), request.getRequestURI(), ex);
        ApiError body = ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred", request.getRequestURI(), List.of());
        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        String path = request instanceof ServletWebRequest servletRequest
                ? servletRequest.getRequest().getRequestURI()
                : "";
        List<String> details = List.of();
        String message;
        if (ex instanceof MethodArgumentNotValidException invalid) {
            message = "Validation failed";
            details = invalid.getBindingResult().getFieldErrors().stream()
                    .map(error -> error.getField() + ": " + error.getDefaultMessage())
                    .sorted()
                    .toList();
        } else if (ex instanceof HttpMessageNotReadableException) {
            message = "Malformed or unreadable request body";
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            message = "Invalid value for parameter '" + mismatch.getName() + "'";
        } else if (ex instanceof TypeMismatchException mismatch) {
            message = "Invalid value for parameter '" + mismatch.getPropertyName() + "'";
        } else if (ex instanceof MissingServletRequestParameterException missing) {
            message = "Missing required parameter '" + missing.getParameterName() + "'";
        } else if (ex instanceof ErrorResponse errorResponse && errorResponse.getBody().getDetail() != null) {
            message = errorResponse.getBody().getDetail();
        } else {
            message = "Request could not be processed";
        }
        log.warn("Request {} rejected with status {}: {}", path, statusCode.value(), message);
        return new ResponseEntity<>(ApiError.of(statusCode, message, path, details), headers, statusCode);
    }

    private ResponseEntity<ApiError> respond(HttpStatus status, String message, HttpServletRequest request,
                                             HttpHeaders headers) {
        log.warn("Request {} {} failed with status {}: {}", request.getMethod(), request.getRequestURI(),
                status.value(), message);
        ApiError body = ApiError.of(status, message, request.getRequestURI(), List.of());
        return new ResponseEntity<>(body, headers, status);
    }
}
