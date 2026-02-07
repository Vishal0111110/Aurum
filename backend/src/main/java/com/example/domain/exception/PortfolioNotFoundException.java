package com.example.domain.exception;

/**
 * PortfolioNotFoundException - Thrown when portfolio is not found
 */
public class PortfolioNotFoundException extends BusinessException {
    
    public PortfolioNotFoundException(String message) {
        super("PORTFOLIO_NOT_FOUND", message);
    }

    public PortfolioNotFoundException(Long portfolioId) {
        super("PORTFOLIO_NOT_FOUND", "Portfolio with ID " + portfolioId + " not found");
    }
}
