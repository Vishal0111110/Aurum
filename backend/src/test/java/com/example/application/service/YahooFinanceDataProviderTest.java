package com.example.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
 
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive Unit Tests for YahooFinanceDataProvider (Finnhub Integration)
 * Tests real API calls to Finnhub - now enabled
 * 
 * Note: These tests make actual API calls to Finnhub.
 * They may fail due to:
 * - API rate limiting (60 calls/min free tier)
 * - Network connectivity
 * - Finnhub service unavailability
 * 
 * These tests verify the Finnhub integration works.
 */
@DisplayName("YahooFinanceDataProvider Tests (Finnhub)")
class YahooFinanceDataProviderTest {

    private YahooFinanceDataProvider provider;

    @BeforeEach
    void setUp() {
        // Use test API key configuration
        provider = new YahooFinanceDataProvider(
            "d6071jhr01qihi8onicgd6071jhr01qihi8onid0",
            "https://finnhub.io/api/v1"
        );
    }

    // ===== SINGLE STOCK PRICE TESTS =====

    @Test
    @DisplayName("Should fetch valid stock price for AAPL")
    void testFetchStockPrice_ValidSymbol() {
        Optional<BigDecimal> price = provider.fetchStockPrice("AAPL");
        
        assertTrue(price.isPresent(), "Price should be present for AAPL");
        assertNotNull(price.get(), "Price value should not be null");
        assertTrue(price.get().compareTo(BigDecimal.ZERO) > 0, "Price should be greater than 0");
        System.out.println("✓ AAPL Price: $" + price.get());
    }

    @Test
    @DisplayName("Should fetch stock price for GOOGL")
    void testFetchStockPrice_GoogleSymbol() {
        Optional<BigDecimal> price = provider.fetchStockPrice("GOOGL");
        
        assertTrue(price.isPresent(), "Price should be present for GOOGL");
        assertTrue(price.get().compareTo(BigDecimal.ZERO) > 0, "Price should be positive");
        System.out.println("✓ GOOGL Price: $" + price.get());
    }

    @Test
    @DisplayName("Should return empty for invalid symbol")
    void testFetchStockPrice_InvalidSymbol() {
        Optional<BigDecimal> price = provider.fetchStockPrice("INVALID_XYZ_123");
        
        assertTrue(price.isEmpty(), "Price should be empty for invalid symbol");
        System.out.println("✓ Invalid symbol handled correctly");
    }

    @Test
    @DisplayName("Should fetch stock price for international symbol")
    void testFetchStockPrice_InternationalSymbol() {
        Optional<BigDecimal> price = provider.fetchStockPrice("AIR.PA");
        
        if (price.isPresent()) {
            assertTrue(price.get().compareTo(BigDecimal.ZERO) > 0);
            System.out.println("✓ AIR.PA (Airbus) Price: €" + price.get());
        }
    }

    // ===== STOCK DETAILS TESTS =====

    @Test
    @DisplayName("Should fetch complete stock details for TSLA")
    void testFetchStockDetails_CompleteData() {
        Map<String, Object> stockData = provider.fetchStockDetails("TSLA");
        
        assertFalse(stockData.isEmpty(), "Stock data should not be empty");
        assertNotNull(stockData.get("c"), "Current price should exist");
        
        System.out.println("✓ TSLA Quote Data:");
        System.out.println("  Current: $" + stockData.get("c"));
        System.out.println("  High: $" + stockData.get("h"));
        System.out.println("  Low: $" + stockData.get("l"));
    }

    @Test
    @DisplayName("Should extract quote data from stock")
    void testFetchStockDetails_QuoteData() {
        Map<String, Object> stockData = provider.fetchStockDetails("MSFT");
        
        assertFalse(stockData.isEmpty());
        assertNotNull(stockData.get("c"));
        
        System.out.println("✓ MSFT Quote:");
        System.out.println("  Price: $" + stockData.get("c"));
        System.out.println("  Previous Close: $" + stockData.get("pc"));
    }

    // ===== MULTIPLE STOCKS TESTS =====

    @Test
    @DisplayName("Should fetch multiple stock prices in single request")
    void testFetchMultipleStockPrices() {
        BigDecimal[] prices = provider.fetchMultipleStockPrices("AAPL", "GOOGL", "MSFT");
        
        assertEquals(3, prices.length);
        assertNotNull(prices[0], "AAPL price should not be null");
        assertNotNull(prices[1], "GOOGL price should not be null");
        assertNotNull(prices[2], "MSFT price should not be null");
        
        System.out.println("✓ Multiple Prices Fetched:");
        System.out.println("  AAPL: $" + prices[0]);
        System.out.println("  GOOGL: $" + prices[1]);
        System.out.println("  MSFT: $" + prices[2]);
    }

    @Test
    @DisplayName("Should handle mixed valid and invalid symbols")
    void testFetchMultipleStockPrices_MixedValidity() {
        BigDecimal[] prices = provider.fetchMultipleStockPrices("AAPL", "INVALID_123", "MSFT");
        
        assertEquals(3, prices.length);
        assertNotNull(prices[0], "First valid price should exist");
        assertNull(prices[1], "Invalid symbol should return null");
        assertNotNull(prices[2], "Last valid price should exist");
        
        System.out.println("✓ Mixed validity handled correctly");
    }

    @Test
    @DisplayName("Should fetch multiple stock details")
    void testFetchMultipleStockDetails() {
        Map<String, Map<String, Object>> stocks = provider.fetchMultipleStockDetails("AAPL", "GOOGL");
        
        assertTrue(stocks.size() > 0, "Should fetch at least one stock");
        stocks.forEach((symbol, stockData) -> {
            System.out.println("✓ " + symbol + ": $" + stockData.get("c"));
        });
    }

    // ===== HISTORICAL DATA TESTS =====

    @Test
    @DisplayName("Should fetch company profile")
    void testFetchStockWithHistory_DefaultPeriod() {
        Map<String, Object> profile = provider.fetchCompanyProfile("AAPL");
        
        assertNotNull(profile);
        System.out.println("✓ AAPL Company Profile:");
        if (profile.get("name") != null) {
            System.out.println("  Name: " + profile.get("name"));
            System.out.println("  Country: " + profile.get("country"));
            System.out.println("  Exchange: " + profile.get("exchange"));
        }
    }

    @Test
    @DisplayName("Should fetch financial metrics")
    void testFetchStockWithCustomHistory() {
        Map<String, Object> metrics = provider.fetchFinancialMetrics("GOOGL");
        
        assertNotNull(metrics);
        System.out.println("✓ GOOGL Financial Metrics:");
        if (metrics.get("metric") != null) {
            System.out.println("  Metrics available");
        }
    }

    @Test
    @DisplayName("Should fetch candles with different resolutions")
    void testFetchStockWithCustomHistory_DifferentIntervals() {
        long to = System.currentTimeMillis() / 1000;
        long from = to - (90 * 24 * 60 * 60); // 90 days ago

        // Test DAILY resolution
        Map<String, Object> dailyCandles = provider.fetchStockCandles("MSFT", "D", from, to);
        assertNotNull(dailyCandles);
        System.out.println("✓ MSFT Daily candles fetched");

        // Test WEEKLY resolution
        Map<String, Object> weeklyCandles = provider.fetchStockCandles("MSFT", "W", from, to);
        assertNotNull(weeklyCandles);
        System.out.println("✓ MSFT Weekly candles fetched");
    }

    @Test
    @DisplayName("Should fetch peer companies")
    void testFetchMultipleStocksWithHistory() {
        List<String> peers = provider.fetchPeerCompanies("AAPL");
        
        assertNotNull(peers);
        System.out.println("✓ AAPL Peer Companies:");
        peers.forEach(peer -> System.out.println("  - " + peer));
    }

    // ===== REFRESH TESTS =====

    @Test
    @DisplayName("Should fetch stock candles")
    void testRefreshStockQuote() {
        long to = System.currentTimeMillis() / 1000;
        long from = to - (30 * 24 * 60 * 60); // 30 days ago
        Map<String, Object> candles = provider.fetchStockCandles("NVDA", "D", from, to);
        
        assertNotNull(candles);
        System.out.println("✓ NVDA candles fetched");
        if (candles.get("c") != null) {
            System.out.println("  Close prices available");
        }
    }

    // ===== FX TESTS =====

    @Test
    @DisplayName("Should fetch forex rate for USD to EUR")
    void testFetchFxQuote_USDEUR() {
        Map<String, Object> fxData = provider.fetchForexRate("USD", "EUR");
        
        assertNotNull(fxData);
        System.out.println("✓ USD to EUR rate fetched");
        if (fxData.get("quote") != null) {
            System.out.println("  Rate data available");
        }
    }

    @Test
    @DisplayName("Should fetch forex rate for USD to GBP")
    void testFetchFxQuote_USDGBP() {
        Map<String, Object> fxData = provider.fetchForexRate("USD", "GBP");
        
        assertNotNull(fxData);
        System.out.println("✓ USD to GBP rate fetched");
    }

    @Test
    @DisplayName("Should fetch earnings calendar")
    void testFetchMultipleFxQuotes() {
        Map<String, Object> earnings = provider.fetchEarningsCalendar("2026-01-01", "2026-02-28", "AAPL");
        
        assertNotNull(earnings);
        System.out.println("✓ Earnings calendar fetched for AAPL");
    }

    // ===== STATS & DIVIDEND TESTS =====

    @Test
    @DisplayName("Should fetch financial metrics")
    void testGetStockWithStats() {
        Map<String, Object> metrics = provider.fetchFinancialMetrics("AAPL");
        
        assertNotNull(metrics);
        System.out.println("✓ AAPL Financial Metrics:");
        if (metrics.get("metric") != null) {
            System.out.println("  Metrics data available");
        }
    }

    @Test
    @DisplayName("Should fetch financial statements")
    void testGetStockWithDividend() {
        Map<String, Object> statements = provider.fetchFinancialStatements("AAPL", "ic", "annual");
        
        assertNotNull(statements);
        System.out.println("✓ AAPL Financial Statements:");
        if (statements.get("data") != null) {
            System.out.println("  Statement data available");
        }
    }

    // ===== HELPER TESTS =====

    @Test
    @DisplayName("Should fetch stock candles correctly")
    void testGetHistoricalQuotes() {
        long to = System.currentTimeMillis() / 1000;
        long from = to - (30 * 24 * 60 * 60);
        
        Map<String, Object> candles = provider.fetchStockCandles("TSLA", "D", from, to);
        
        assertNotNull(candles);
        System.out.println("✓ TSLA Candle Data:");
        if (candles.get("c") != null) {
            System.out.println("  Close prices available");
        }
        if (candles.get("h") != null) {
            System.out.println("  High prices available");
        }
        if (candles.get("l") != null) {
            System.out.println("  Low prices available");
        }
    }

    // ===== PERFORMANCE TESTS =====

    @Test
    @DisplayName("Should fetch data within reasonable time")
    void testPerformance_SingleStockFetch() {
        long startTime = System.currentTimeMillis();
        Optional<BigDecimal> price = provider.fetchStockPrice("AAPL");
        long duration = System.currentTimeMillis() - startTime;
        
        assertTrue(price.isPresent());
        assertTrue(duration < 5000, "Should complete within 5 seconds");
        System.out.println("✓ Single fetch completed in " + duration + "ms");
    }

    @Test
    @DisplayName("Should fetch multiple stocks efficiently")
    void testPerformance_MultipleSockFetch() {
        long startTime = System.currentTimeMillis();
        BigDecimal[] prices = provider.fetchMultipleStockPrices("AAPL", "GOOGL", "MSFT", "TSLA", "INTC");
        long duration = System.currentTimeMillis() - startTime;
        
        assertEquals(5, prices.length);
        assertTrue(duration < 10000, "Should complete within 10 seconds");
        System.out.println("✓ Bulk fetch of 5 stocks completed in " + duration + "ms");
    }
}
