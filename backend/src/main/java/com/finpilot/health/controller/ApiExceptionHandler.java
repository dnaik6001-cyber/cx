package com.finpilot.health.controller;

import com.finpilot.health.dto.ApiError;
import com.finpilot.auth.exception.InvalidCredentialsException;
import com.finpilot.auth.exception.InvalidActionTokenException;
import com.finpilot.auth.exception.InvalidCurrentPasswordException;
import com.finpilot.auth.exception.InvalidRequestException;
import com.finpilot.auth.exception.InvalidRefreshTokenException;
import com.finpilot.auth.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiError> handleDatabaseFailure(
            HttpServletRequest request
    ) {
        return errorResponse(
                request,
                HttpStatus.SERVICE_UNAVAILABLE,
                "Database operation failed"
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        return errorResponse(request, HttpStatus.CONFLICT, "The requested change conflicts with existing data");
    }

    @ExceptionHandler({InvalidCredentialsException.class, InvalidRefreshTokenException.class})
    public ResponseEntity<ApiError> handleAuthenticationFailure(HttpServletRequest request) {
        return errorResponse(request, HttpStatus.UNAUTHORIZED, "Authentication failed");
    }

    @ExceptionHandler({InvalidActionTokenException.class, InvalidCurrentPasswordException.class})
    public ResponseEntity<ApiError> handleInvalidCredentials(HttpServletRequest request) {
        return errorResponse(request, HttpStatus.BAD_REQUEST, "The supplied credentials are invalid");
    }

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<ApiError> handleInvalidRequest(
            InvalidRequestException exception,
            HttpServletRequest request
    ) {
        return errorResponse(request, HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(HttpServletRequest request) {
        return errorResponse(request, HttpStatus.NOT_FOUND, "The requested resource was not found");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ApiError> handleInvalidRequest(HttpServletRequest request) {
        return errorResponse(request, HttpStatus.BAD_REQUEST, "Request validation failed");
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<ApiError> handleMailUnavailable(HttpServletRequest request) {
        return errorResponse(request, HttpStatus.SERVICE_UNAVAILABLE, "Email delivery is unavailable");
    }

    private ResponseEntity<ApiError> errorResponse(
            HttpServletRequest request,
            HttpStatus status,
            String message
    ) {
        ApiError error = new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );
        return ResponseEntity.status(status).body(error);
    }
}
