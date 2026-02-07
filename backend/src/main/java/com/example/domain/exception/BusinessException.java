package com.example.domain.exception;

/**
 * BusinessException - Base exception for business rule violations
 * Used for domain-level errors that should be caught and handled gracefully
 * 
 * SOLID: Single Responsibility - represents business logic violations
 */
public class BusinessException extends RuntimeException {
    
    private final String errorCode;

    public BusinessException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public BusinessException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
