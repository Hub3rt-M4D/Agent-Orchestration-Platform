package com.flabs.admin_service.shared.exceptions;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ErrorResponse> handleBaseException(BaseException ex) {
        log.warn("Excepcion de dominio capturada type='{}' status={} message='{}'",
                ex.getClass().getSimpleName(), ex.geHttpStatus().value(), ex.getMessage());
        return ResponseEntity
                .status(ex.geHttpStatus())
                .body(ErrorResponse.from(ex));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        log.warn("Error de validacion capturado violationCount={} message='{}'",
                ex.getConstraintViolations().size(), ex.getMessage());
        ErrorResponse body = new ErrorResponse(
                "VALIDATION_ERROR",
                ex.getMessage(),
                400,
                Instant.now());
        return ResponseEntity.badRequest().body(body);
    }
}
