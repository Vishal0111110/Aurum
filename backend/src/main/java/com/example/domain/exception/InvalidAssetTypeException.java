package com.example.domain.exception;

/**
 * InvalidAssetTypeException - Thrown when asset type is invalid
 */
public class InvalidAssetTypeException extends BusinessException {
    
    public InvalidAssetTypeException(String assetType) {
        super("INVALID_ASSET_TYPE", 
              "Invalid asset type: " + assetType + ". Must be one of: STOCK, BOND, ETF, CASH");
    }
}
