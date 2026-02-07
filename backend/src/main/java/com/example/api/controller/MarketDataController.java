    /**
     * Gets historical quotes from cache only (no fallback)
     */
    @GetMapping("/history/{ticker}/cache")
    @Operation(summary = "Get historical quotes from cache only", 
               description = "Retrieves historical price quotes for a symbol and resolution from the cache table only")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historical data retrieved from cache"),
        @ApiResponse(responseCode = "404", description = "No fresh cache found for symbol/resolution/range")
    })
    public ResponseEntity<Object> getHistoricalQuotesFromCache(
            @PathVariable String ticker,
            @RequestParam long fromTimestamp,
            @RequestParam long toTimestamp,
            @RequestParam(defaultValue = "D") String resolution) {
        var cached = marketDataService.getHistoricalQuotesFromCache(ticker, fromTimestamp, toTimestamp, resolution);
        if (cached != null) {
            return ResponseEntity.ok(cached);
        } else {
            return ResponseEntity.status(404).body("No fresh cache found");
        }
    }
package com.example.api.controller;

import com.example.api.dto.MarketPriceResponseDTO;
import com.example.application.service.MarketDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/**
 * MarketDataController - REST API for market data from Finnhub
 * 
 * API Endpoints:
 * - GET /api/v1/market/price/{ticker} - Get latest price
 * - GET /api/v1/market/price/{ticker}/refresh - Fetch from Finnhub
 * - GET /api/v1/market/price/{ticker}/sync - Smart sync if stale
 * - GET /api/v1/market/stock/{ticker} - Get complete stock data
 * - GET /api/v1/market/stock/{ticker}/stats - Get financial metrics
 * - GET /api/v1/market/stock/{ticker}/dividend - Get company profile
 * - GET /api/v1/market/history/{ticker} - Get historical candles
 * - GET /api/v1/market/fx/{from}/{to} - Get forex rate
 */
@RestController
@RequestMapping("/api/v1/market")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Market Data", description = "Market price, statistics, historical data, and FX APIs")
public class MarketDataController {

    private final MarketDataService marketDataService;

    /**
     * Gets the latest price for an asset
     */
    @GetMapping("/price/{ticker}")
    @Operation(summary = "Get latest price", 
               description = "Retrieves the latest price snapshot for an asset from cache")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Price retrieved successfully",
                     content = @Content(schema = @Schema(implementation = MarketPriceResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Asset or price data not found")
    })
    public ResponseEntity<MarketPriceResponseDTO> getLatestPrice(@PathVariable String ticker) {
        log.info("GET /api/v1/market/price/{} - Getting latest price", ticker);
        MarketPriceResponseDTO response = marketDataService.getLatestPrice(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Fetches current price from Yahoo Finance and records it
     */
    @GetMapping("/price/{ticker}/refresh")
    @Operation(summary = "Fetch and refresh price from Yahoo Finance", 
               description = "Fetches the latest price from Yahoo Finance API and records it in the system")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Price fetched and recorded successfully",
                     content = @Content(schema = @Schema(implementation = MarketPriceResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Asset not found or failed to fetch from Yahoo Finance"),
        @ApiResponse(responseCode = "503", description = "Yahoo Finance API unavailable")
    })
    public ResponseEntity<MarketPriceResponseDTO> refreshPriceFromYahoo(@PathVariable String ticker) {
        log.info("GET /api/v1/market/price/{}/refresh - Refreshing price from Yahoo Finance", ticker);
        MarketPriceResponseDTO response = marketDataService.fetchAndRecordFromYahooFinance(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Fetches price from Yahoo Finance only if current price is stale
     */
    @GetMapping("/price/{ticker}/sync")
    @Operation(summary = "Sync price if stale", 
               description = "Fetches price from Yahoo Finance only if cached price is older than 1 hour")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Price synchronized successfully",
                     content = @Content(schema = @Schema(implementation = MarketPriceResponseDTO.class))),
        @ApiResponse(responseCode = "404", description = "Asset not found or failed to fetch from Yahoo Finance")
    })
    public ResponseEntity<MarketPriceResponseDTO> syncPriceIfStale(@PathVariable String ticker) {
        log.info("GET /api/v1/market/price/{}/sync - Syncing price if stale from Yahoo Finance", ticker);
        MarketPriceResponseDTO response = marketDataService.fetchIfStaleFromYahooFinance(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Fetches multiple stock prices in bulk
     */
    @GetMapping("/prices")
    @Operation(summary = "Fetch multiple stock prices", 
               description = "Fetches and records prices for multiple stocks in a single request")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prices fetched successfully"),
        @ApiResponse(responseCode = "400", description = "No tickers provided")
    })
    public ResponseEntity<Map<String, MarketPriceResponseDTO>> fetchMultiplePrices(
            @RequestParam String[] tickers) {
        log.info("GET /api/v1/market/prices - Fetching prices for {} tickers", tickers.length);
        Map<String, MarketPriceResponseDTO> responses = marketDataService.fetchAndRecordMultipleFromYahoo(tickers);
        return ResponseEntity.ok(responses);
    }

    /**
     * Gets complete stock information
     */
    @GetMapping("/stock/{ticker}")
    @Operation(summary = "Get complete stock data", 
               description = "Retrieves comprehensive stock information including quote, stats, and dividend data")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Stock data retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<Map<String, Object>> getStockData(@PathVariable String ticker) {
        log.info("GET /api/v1/market/stock/{} - Getting complete stock data", ticker);
        
        Map<String, Object> result = new HashMap<>();
        
        var priceAndChange = marketDataService.getStockPriceAndChange(ticker);
        result.put("priceAndChange", priceAndChange);
        
        var stats = marketDataService.getStockStatistics(ticker);
        result.put("statistics", stats);
        
        var dividend = marketDataService.getStockDividend(ticker);
        result.put("dividend", dividend);
        
        return ResponseEntity.ok(result);
    }

    /**
     * Gets stock price with change percentage
     */
    @GetMapping("/stock/{ticker}/price-change")
    @Operation(summary = "Get price and change", 
               description = "Retrieves current price and percentage change for a stock")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Price and change retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<Map<String, BigDecimal>> getPriceAndChange(@PathVariable String ticker) {
        log.info("GET /api/v1/market/stock/{}/price-change - Getting price and change", ticker);
        Map<String, BigDecimal> response = marketDataService.getStockPriceAndChange(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets stock statistics (PE, PEG, EPS, etc.)
     */
    @GetMapping("/stock/{ticker}/stats")
    @Operation(summary = "Get stock statistics", 
               description = "Retrieves statistics like PE ratio, PEG, EPS, market cap, book value")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Statistics retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<Map<String, Object>> getStockStats(@PathVariable String ticker) {
        log.info("GET /api/v1/market/stock/{}/stats - Getting stock statistics", ticker);
        Map<String, Object> response = marketDataService.getStockStatistics(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets dividend information
     */
    @GetMapping("/stock/{ticker}/dividend")
    @Operation(summary = "Get dividend information", 
               description = "Retrieves dividend information including pay date, ex date, and annual yield")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Dividend info retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<Map<String, Object>> getDividendInfo(@PathVariable String ticker) {
        log.info("GET /api/v1/market/stock/{}/dividend - Getting dividend information", ticker);
        Map<String, Object> response = marketDataService.getStockDividend(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets historical quotes (default: last 1 year)
     */
    @GetMapping("/history/{ticker}")
    @Operation(summary = "Get historical quotes (1 year)", 
               description = "Retrieves historical price quotes for the last year at daily intervals")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historical data retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<List<Map<String, Object>>> getHistoricalQuotes(@PathVariable String ticker) {
        log.info("GET /api/v1/market/history/{} - Getting historical quotes", ticker);
        List<Map<String, Object>> response = marketDataService.getHistoricalQuotes(ticker);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets historical quotes for custom period
     */
    @GetMapping("/history/{ticker}/period")
    @Operation(summary = "Get historical candles for period", 
               description = "Retrieves historical OHLCV data for a custom date range with resolution")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Historical data retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid date range or resolution")
    })
    public ResponseEntity<Map<String, Object>> getHistoricalQuotesForPeriod(
            @PathVariable String ticker,
            @RequestParam long fromTimestamp,
            @RequestParam long toTimestamp,
            @RequestParam(defaultValue = "D") String resolution) {
        log.info("GET /api/v1/market/history/{}/period - Getting historical quotes for period", ticker);
        
        Map<String, Object> response = marketDataService.getHistoricalQuotesForPeriod(ticker, fromTimestamp, toTimestamp, resolution);
        return ResponseEntity.ok(response);
    }

    /**
     * Gets FX (currency exchange) quote
     */
    @GetMapping("/fx/{from}/{to}")
    @Operation(summary = "Get forex rate", 
               description = "Retrieves foreign exchange rate (e.g., USD to EUR)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Forex rate retrieved successfully"),
        @ApiResponse(responseCode = "404", description = "Currency pair not found or unavailable")
    })
    public ResponseEntity<Map<String, Object>> getFxQuote(
            @PathVariable String from, 
            @PathVariable String to) {
        log.info("GET /api/v1/market/fx/{}/{} - Getting FX quote", from, to);
        
        Map<String, Object> fxData = marketDataService.getFxQuote(from, to);
        
        if (!fxData.isEmpty()) {
            return ResponseEntity.ok(fxData);
        }
        
        return ResponseEntity.notFound().build();
    }

    /**
     * Gets multiple FX quotes
     */
    @GetMapping("/fx")
    @Operation(summary = "Get multiple forex rates", 
               description = "Retrieves foreign exchange rates for multiple currency pairs")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Forex rates retrieved successfully"),
        @ApiResponse(responseCode = "400", description = "No pairs provided")
    })
    public ResponseEntity<Map<String, Map<String, Object>>> getMultipleFxQuotes(@RequestParam String[] pairs) {
        log.info("GET /api/v1/market/fx - Getting {} FX quotes", pairs.length);
        
        Map<String, Map<String, Object>> fxRates = marketDataService.getMultipleFxQuotes(pairs);
        return ResponseEntity.ok(fxRates);
    }

    /**
     * Refreshes real-time quote data (stats and dividends)
     * Use sparingly - only for critical updates
     */
    @PostMapping("/stock/{ticker}/refresh-quote")
    @Operation(summary = "Refresh real-time quote data", 
               description = "Refreshes quote, stats, and dividend data in a single request. Use sparingly.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Quote data refreshed successfully"),
        @ApiResponse(responseCode = "404", description = "Stock not found")
    })
    public ResponseEntity<MarketPriceResponseDTO> refreshQuote(@PathVariable String ticker) {
        log.info("POST /api/v1/market/stock/{}/refresh-quote - Refreshing real-time quote", ticker);
        MarketPriceResponseDTO response = marketDataService.refreshStockQuoteFromYahoo(ticker);
        return ResponseEntity.ok(response);
    }
}

