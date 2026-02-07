package com.example.domain.exception;

/**
 * InsufficientQuantityException - Thrown when trying to sell more than held
 */
public class InsufficientQuantityException extends BusinessException {
    
    public InsufficientQuantityException(String ticker, java.math.BigDecimal held, java.math.BigDecimal attempting) {
        super("INSUFFICIENT_QUANTITY", 
              String.format("Cannot sell %s of %s. Currently holding %s", 
                  attempting, ticker, held));
    }

    public InsufficientQuantityException(String message) {
        super("INSUFFICIENT_QUANTITY", message);
    }
}
