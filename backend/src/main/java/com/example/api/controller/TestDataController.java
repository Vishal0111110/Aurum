package com.example.api.controller;

import com.example.domain.entity.Asset;
import com.example.domain.entity.PriceSnapshot;
import com.example.domain.repository.AssetRepository;
import com.example.domain.repository.PriceSnapshotRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * TestDataController - Populate test data without hitting Yahoo Finance API
 * 
 * Use this for development/testing to avoid rate limiting from external APIs
 * 
 * IMPORTANT: Remove or disable this in production!
 */
@RestController
@RequestMapping("/api/v1/test")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Test Data", description = "Test data endpoints (development only)")
public class TestDataController {

    private final AssetRepository assetRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;

    /**
     * Creates test assets with mock prices
     * Useful for development when Yahoo Finance API is rate-limited
     */
    @PostMapping("/setup")
    @Operation(summary = "Setup test data", description = "Creates sample assets with mock prices for testing")
    public ResponseEntity<Map<String, Object>> setupTestData() {
        log.info("Setting up test data");
        
        Map<String, Object> result = new HashMap<>();
        List<String> created = new ArrayList<>();
        
        // Test data: ticker, price, company name
        String[][] testData = {
            {"AAPL", "195.50", "Apple Inc."},
            {"MSFT", "430.25", "Microsoft Corporation"},
            {"GOOGL", "140.80", "Alphabet Inc."},
            {"TSLA", "242.50", "Tesla Inc."},
            {"AMZN", "180.75", "Amazon.com Inc."}
        };
        
        for (String[] data : testData) {
            String ticker = data[0];
            BigDecimal price = new BigDecimal(data[1]);
            
            // Check if asset already exists
            if (assetRepository.findByTicker(ticker).isPresent()) {
                log.info("Asset {} already exists, skipping", ticker);
                continue;
            }
            
            // Create asset
            Asset asset = Asset.builder()
                .ticker(ticker)
                .assetType(Asset.AssetType.STOCK)
                .currency("USD")
                .build();
            
            Asset savedAsset = assetRepository.save(asset);
            
            // Record price snapshot
            PriceSnapshot snapshot = PriceSnapshot.builder()
                .asset(savedAsset)
                .price(price)
                .source("TEST")
                .build();
            
            priceSnapshotRepository.save(snapshot);
            created.add(ticker + " @ $" + price);
            
            log.info("Created test asset: {} @ ${}", ticker, price);
        }
        
        result.put("status", "success");
        result.put("message", "Test data created successfully");
        result.put("assets_created", created);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    /**
     * Creates a single test asset with mock price
     */
    @PostMapping("/asset/{ticker}/{price}")
    @Operation(summary = "Create a test asset", description = "Creates a single asset with mock price")
    public ResponseEntity<Map<String, Object>> createTestAsset(
            @PathVariable String ticker,
            @PathVariable String price) {
        
        log.info("Creating test asset: {} @ ${}", ticker, price);
        
        Map<String, Object> result = new HashMap<>();
        
        // Check if exists
        if (assetRepository.findByTicker(ticker).isPresent()) {
            result.put("status", "error");
            result.put("message", "Asset " + ticker + " already exists");
            return ResponseEntity.badRequest().body(result);
        }
        
        try {
            BigDecimal priceValue = new BigDecimal(price);
            
            // Create asset
            Asset asset = Asset.builder()
                .ticker(ticker)
                .assetType(Asset.AssetType.STOCK)
                .currency("USD")
                .build();
            
            Asset savedAsset = assetRepository.save(asset);
            
            // Record price
            PriceSnapshot snapshot = PriceSnapshot.builder()
                .asset(savedAsset)
                .price(priceValue)
                .source("TEST")
                .build();
            
            priceSnapshotRepository.save(snapshot);
            
            result.put("status", "success");
            result.put("ticker", ticker);
            result.put("price", priceValue);
            result.put("created_at", savedAsset.getCreatedAt());
            
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
            
        } catch (NumberFormatException e) {
            result.put("status", "error");
            result.put("message", "Invalid price format: " + price);
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * Updates price for a test asset
     */
    @PostMapping("/asset/{ticker}/price/{price}")
    @Operation(summary = "Update test asset price", description = "Updates the price for an existing asset")
    public ResponseEntity<Map<String, Object>> updateTestAssetPrice(
            @PathVariable String ticker,
            @PathVariable String price) {
        
        log.info("Updating test asset price: {} to ${}", ticker, price);
        
        Map<String, Object> result = new HashMap<>();
        
        try {
            BigDecimal priceValue = new BigDecimal(price);
            
            Asset asset = assetRepository.findByTicker(ticker)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found: " + ticker));
            
            // Record new price
            PriceSnapshot snapshot = PriceSnapshot.builder()
                .asset(asset)
                .price(priceValue)
                .source("TEST")
                .build();
            
            priceSnapshotRepository.save(snapshot);
            
            result.put("status", "success");
            result.put("ticker", ticker);
            result.put("price", priceValue);
            result.put("updated_at", LocalDateTime.now());
            
            return ResponseEntity.ok(result);
            
        } catch (NumberFormatException e) {
            result.put("status", "error");
            result.put("message", "Invalid price format: " + price);
            return ResponseEntity.badRequest().body(result);
        }
    }

    /**
     * Lists all test assets
     */
    @GetMapping("/assets")
    @Operation(summary = "List all test assets", description = "Lists all assets in the database")
    public ResponseEntity<List<Map<String, Object>>> listTestAssets() {
        log.info("Listing all test assets");
        
        List<Map<String, Object>> assets = new ArrayList<>();
        assetRepository.findAll().forEach(asset -> {
            Map<String, Object> assetMap = new HashMap<>();
            assetMap.put("id", asset.getId());
            assetMap.put("ticker", asset.getTicker());
            assetMap.put("type", asset.getAssetType());
            assetMap.put("currency", asset.getCurrency());
            assetMap.put("created_at", asset.getCreatedAt());
            assets.add(assetMap);
        });
        
        return ResponseEntity.ok(assets);
    }

    /**
     * Clears all test data
     * WARNING: This deletes all assets (which cascades to price snapshots via SQL)!
     */
    @DeleteMapping("/clear")
    @Operation(summary = "Clear all test data", description = "WARNING: Deletes all assets!")
    public ResponseEntity<Map<String, String>> clearTestData() {
        log.warn("CLEARING ALL TEST DATA");
        
        // Only delete assets - cascade will handle price snapshots at DB level
        // This bypasses the @PreRemove hook which prevents deletion
        assetRepository.deleteAllInBatch();
        
        Map<String, String> result = new HashMap<>();
        result.put("status", "success");
        result.put("message", "All test data cleared");
        
        return ResponseEntity.ok(result);
    }
}
