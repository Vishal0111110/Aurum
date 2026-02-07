package com.example.api.exception;

import com.example.api.dto.ErrorResponseDTO;
import com.example.domain.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/**
 * GlobalExceptionHandler - Centralized error handling for production-grade API
 * 
 * Design Pattern: Exception Translation
 * - Converts domain exceptions to HTTP responses
 * - Provides consistent error format across API
 * - Enforces SOLID: Separation of Concerns
 * 
 * Error Response Format:
 * {
 *   "timestamp": "2026-02-01T11:00:00Z",
 *   "status": 400,
 *   "errorCode": "INSUFFICIENT_QUANTITY",
 *   "message": "Cannot sell more than held",
 *   "path": "/api/v1/portfolio/positions/sell"
 * }
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Handles all business exceptions
     * Maps to appropriate HTTP status codes
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessException(
            BusinessException ex,
            WebRequest request) {

        log.warn("Business exception: code={}, message={}", ex.getErrorCode(), ex.getMessage());

        HttpStatus status = mapErrorCodeToStatus(ex.getErrorCode());

        ErrorResponseDTO error = ErrorResponseDTO.builder()
            .timestamp(LocalDateTime.now())
            .status(status.value())
            .errorCode(ex.getErrorCode())
            .message(ex.getMessage())
            .path(request.getDescription(false).replace("uri=", ""))
            .build();

        return ResponseEntity.status(status).body(error);
    }

    /**
     * Handles validation errors (Bean Validation)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidationException(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        log.warn("Validation error: {}", ex.getMessage());

        String message = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .collect(Collectors.joining(", "));

        ErrorResponseDTO error = ErrorResponseDTO.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.BAD_REQUEST.value())
            .errorCode("VALIDATION_ERROR")
            .message(message)
            .path(request.getDescription(false).replace("uri=", ""))
            .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    /**
     * Handles all other exceptions (fallback)
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGeneralException(
            Exception ex,
            WebRequest request) {

        log.error("Unexpected exception: {}", ex.getMessage(), ex);

        ErrorResponseDTO error = ErrorResponseDTO.builder()
            .timestamp(LocalDateTime.now())
            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
            .errorCode("INTERNAL_ERROR")
            .message("An unexpected error occurred. Please contact support.")
            .path(request.getDescription(false).replace("uri=", ""))
            .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

    /**
     * Maps error codes to HTTP status codes
     */
    private HttpStatus mapErrorCodeToStatus(String errorCode) {
        return switch (errorCode) {
            case "PORTFOLIO_NOT_FOUND", "ASSET_NOT_FOUND", "POSITION_NOT_FOUND",
                 "HYPOTHESIS_NOT_FOUND", "PAPER_TRADING_NOT_FOUND", "PROMOTION_CHECKLIST_NOT_FOUND",
                 "DECISION_NOT_FOUND", "ATTRIBUTION_NOT_FOUND" -> HttpStatus.NOT_FOUND;
            case "INSUFFICIENT_QUANTITY", "INVALID_ASSET_TYPE" -> HttpStatus.BAD_REQUEST;
            case "SINGLE_PORTFOLIO_CONSTRAINT" -> HttpStatus.CONFLICT;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
