package com.example.domain.exception;

/**
 * AssetNotFoundException - Thrown when asset is not found
 */
public class AssetNotFoundException extends BusinessException {
    
    public AssetNotFoundException(String ticker) {
        super("ASSET_NOT_FOUND", "Asset with ticker " + ticker + " not found");
    }

    public AssetNotFoundException(Long assetId) {
        super("ASSET_NOT_FOUND", "Asset with ID " + assetId + " not found");
    }
}
