package com.smartparking.exception;

import lombok.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
class ErrorResponse {
    private int status;
    private String error;
    private String message;
    private Map<String, String> validationErrors;
    private LocalDateTime timestamp;
}

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errs = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(e ->
                errs.put(((FieldError) e).getField(), e.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Validation Failed", "Input validation failed", errs);
    }

    @ExceptionHandler(NoSpotAvailableException.class)
    public ResponseEntity<ErrorResponse> handleNoSpot(NoSpotAvailableException ex) {
        return build(HttpStatus.CONFLICT, "No Spot Available", ex.getMessage(), null);
    }

    @ExceptionHandler(VehicleAlreadyParkedException.class)
    public ResponseEntity<ErrorResponse> handleAlreadyParked(VehicleAlreadyParkedException ex) {
        return build(HttpStatus.CONFLICT, "Vehicle Already Parked", ex.getMessage(), null);
    }

    @ExceptionHandler(TicketNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleTicketNotFound(TicketNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "Ticket Not Found", ex.getMessage(), null);
    }

    @ExceptionHandler(InvalidOperationException.class)
    public ResponseEntity<ErrorResponse> handleInvalid(InvalidOperationException ex) {
        return build(HttpStatus.BAD_REQUEST, "Invalid Operation", ex.getMessage(), null);
    }

    /** Concurrency conflict — two threads tried to take the same spot */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleConcurrency(ObjectOptimisticLockingFailureException ex) {
        log.warn("Concurrency conflict: {}", ex.getMessage());
        return build(HttpStatus.CONFLICT, "Concurrency Conflict",
                "Another request modified this resource. Please retry.", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred. Please try again.", null);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String error,
                                                  String message, Map<String, String> errs) {
        ErrorResponse r = ErrorResponse.builder()
                .status(status.value()).error(error).message(message)
                .validationErrors(errs).timestamp(LocalDateTime.now()).build();
        return ResponseEntity.status(status).body(r);
    }
}
