package com.example.domain.exception;

/**
 * PositionNotFoundException - Thrown when position is not found
 */
public class PositionNotFoundException extends BusinessException {
    
    public PositionNotFoundException(String ticker) {
        super("POSITION_NOT_FOUND", "Position for asset " + ticker + " not found in portfolio");
    }

    public PositionNotFoundException(Long portfolioId, Long assetId) {
        super("POSITION_NOT_FOUND", 
              "Position for portfolio " + portfolioId + " and asset " + assetId + " not found");
    }
}
