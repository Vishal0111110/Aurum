package com.example.api.controller;

import com.example.api.dto.MarketPriceResponseDTO;
import com.example.api.exception.GlobalExceptionHandler;
import com.example.application.service.MarketDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Comprehensive Unit Tests for MarketDataController
 * Tests REST API endpoints with mocked service
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MarketDataController Tests")
class MarketDataControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MarketDataService marketDataService;

    private MarketDataController controller;

    @BeforeEach
    void setUp() {
        controller = new MarketDataController(marketDataService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ===== PRICE ENDPOINT TESTS =====

    @Test
    @DisplayName("GET /api/v1/market/price/{ticker} - Should return latest price")
    void testGetLatestPrice_Success() throws Exception {
        // Arrange
        MarketPriceResponseDTO mockResponse = MarketPriceResponseDTO.builder()
                .ticker("AAPL")
                .price(new BigDecimal("150.00"))
                .source("YAHOO")
                .capturedAt(LocalDateTime.now())
                .ageInSeconds(300L)
                .isStale(false)
                .build();

        when(marketDataService.getLatestPrice("AAPL")).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/price/AAPL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.price").value(150.00))
                .andExpect(jsonPath("$.source").value("YAHOO"));

        verify(marketDataService, times(1)).getLatestPrice("AAPL");
        System.out.println("✓ GET /price/AAPL - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/price/{ticker} - Should return 404 for invalid ticker")
    void testGetLatestPrice_NotFound() throws Exception {
        // Arrange
        when(marketDataService.getLatestPrice("INVALID"))
                .thenThrow(new com.example.domain.exception.AssetNotFoundException("INVALID"));

        // Act & Assert - should return 404 via GlobalExceptionHandler
        mockMvc.perform(get("/api/v1/market/price/INVALID")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("ASSET_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Asset with ticker INVALID not found"));

        System.out.println("✓ GET /price/INVALID - 404 Error returned");
    }

    @Test
    @DisplayName("GET /api/v1/market/price/{ticker}/refresh - Should refresh from Yahoo")
    void testRefreshPriceFromYahoo() throws Exception {
        // Arrange
        MarketPriceResponseDTO mockResponse = MarketPriceResponseDTO.builder()
                .ticker("GOOGL")
                .price(new BigDecimal("2800.00"))
                .source("YAHOO")
                .capturedAt(LocalDateTime.now())
                .ageInSeconds(5L)
                .isStale(false)
                .build();

        when(marketDataService.fetchAndRecordFromYahooFinance("GOOGL")).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/price/GOOGL/refresh")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("GOOGL"))
                .andExpect(jsonPath("$.source").value("YAHOO"));

        verify(marketDataService, times(1)).fetchAndRecordFromYahooFinance("GOOGL");
        System.out.println("✓ GET /price/GOOGL/refresh - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/price/{ticker}/sync - Should sync if stale")
    void testSyncPriceIfStale() throws Exception {
        // Arrange
        MarketPriceResponseDTO mockResponse = MarketPriceResponseDTO.builder()
                .ticker("MSFT")
                .price(new BigDecimal("350.00"))
                .source("YAHOO")
                .capturedAt(LocalDateTime.now())
                .ageInSeconds(120L)
                .isStale(false)
                .build();

        when(marketDataService.fetchIfStaleFromYahooFinance("MSFT")).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/price/MSFT/sync")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("MSFT"));

        verify(marketDataService, times(1)).fetchIfStaleFromYahooFinance("MSFT");
        System.out.println("✓ GET /price/MSFT/sync - Success");
    }

    // ===== MULTIPLE PRICES ENDPOINT TESTS =====

    @Test
    @DisplayName("GET /api/v1/market/prices - Should return multiple prices")
    void testFetchMultiplePrices() throws Exception {
        // Arrange
        Map<String, MarketPriceResponseDTO> mockResponses = new HashMap<>();
        mockResponses.put("AAPL", MarketPriceResponseDTO.builder()
                .ticker("AAPL")
                .price(new BigDecimal("150.00"))
                .source("YAHOO")
                .build());
        mockResponses.put("GOOGL", MarketPriceResponseDTO.builder()
                .ticker("GOOGL")
                .price(new BigDecimal("2800.00"))
                .source("YAHOO")
                .build());

        when(marketDataService.fetchAndRecordMultipleFromYahoo("AAPL", "GOOGL"))
                .thenReturn(mockResponses);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/prices")
                .param("tickers", "AAPL")
                .param("tickers", "GOOGL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.AAPL.ticker").value("AAPL"))
                .andExpect(jsonPath("$.GOOGL.ticker").value("GOOGL"));

        verify(marketDataService, times(1)).fetchAndRecordMultipleFromYahoo("AAPL", "GOOGL");
        System.out.println("✓ GET /prices (multiple) - Success");
    }

    // ===== STOCK DATA ENDPOINT TESTS =====

    @Test
    @DisplayName("GET /api/v1/market/stock/{ticker} - Should return complete stock data")
    void testGetStockData() throws Exception {
        // Arrange
        Map<String, BigDecimal> priceAndChange = new HashMap<>();
        priceAndChange.put("price", new BigDecimal("150.00"));
        priceAndChange.put("change", new BigDecimal("2.50"));
        priceAndChange.put("changePercent", new BigDecimal("1.69"));

        Map<String, Object> stats = new HashMap<>();
        stats.put("pe", new BigDecimal("25.5"));
        stats.put("eps", new BigDecimal("5.89"));

        Map<String, Object> dividend = new HashMap<>();
        dividend.put("annualYield", new BigDecimal("0.60"));

        when(marketDataService.getStockPriceAndChange("AAPL")).thenReturn(priceAndChange);
        when(marketDataService.getStockStatistics("AAPL")).thenReturn(stats);
        when(marketDataService.getStockDividend("AAPL")).thenReturn(dividend);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/stock/AAPL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceAndChange.price").value(150.00))
                .andExpect(jsonPath("$.statistics.pe").value(25.5))
                .andExpect(jsonPath("$.dividend.annualYield").value(0.60));

        System.out.println("✓ GET /stock/AAPL - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/stock/{ticker}/price-change - Should return price and change")
    void testGetPriceAndChange() throws Exception {
        // Arrange
        Map<String, BigDecimal> mockData = new HashMap<>();
        mockData.put("price", new BigDecimal("150.00"));
        mockData.put("change", new BigDecimal("2.50"));
        mockData.put("changePercent", new BigDecimal("1.69"));

        when(marketDataService.getStockPriceAndChange("AAPL")).thenReturn(mockData);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/stock/AAPL/price-change")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(150.00))
                .andExpect(jsonPath("$.changePercent").value(1.69));

        System.out.println("✓ GET /stock/AAPL/price-change - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/stock/{ticker}/stats - Should return statistics")
    void testGetStockStats() throws Exception {
        // Arrange
        Map<String, Object> mockStats = new HashMap<>();
        mockStats.put("pe", new BigDecimal("25.5"));
        mockStats.put("peg", new BigDecimal("2.1"));
        mockStats.put("eps", new BigDecimal("5.89"));
        mockStats.put("marketCap", new BigDecimal("2500000000000"));

        when(marketDataService.getStockStatistics("AAPL")).thenReturn(mockStats);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/stock/AAPL/stats")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pe").value("25.5"))
                .andExpect(jsonPath("$.eps").value("5.89"));

        System.out.println("✓ GET /stock/AAPL/stats - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/stock/{ticker}/dividend - Should return dividend info")
    void testGetDividendInfo() throws Exception {
        // Arrange
        Map<String, Object> mockDividend = new HashMap<>();
        mockDividend.put("annualYield", new BigDecimal("0.60"));

        when(marketDataService.getStockDividend("MSFT")).thenReturn(mockDividend);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/stock/MSFT/dividend")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.annualYield").value(0.60));

        System.out.println("✓ GET /stock/MSFT/dividend - Success");
    }

    // ===== HISTORICAL DATA ENDPOINT TESTS =====

    @Test
    @DisplayName("GET /api/v1/market/history/{ticker} - Should return historical quotes")
    void testGetHistoricalQuotes() throws Exception {
        // Arrange
        List<Map<String, Object>> mockHistory = new ArrayList<>();
        // Empty list for Finnhub (use fetchStockCandles instead)

        when(marketDataService.getHistoricalQuotes("AAPL")).thenReturn(mockHistory);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/history/AAPL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(marketDataService, times(1)).getHistoricalQuotes("AAPL");
        System.out.println("✓ GET /history/AAPL - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/history/{ticker}/period - Should return period history")
    void testGetHistoricalQuotesForPeriod() throws Exception {
        // Arrange
        Map<String, Object> mockCandles = new HashMap<>();

        when(marketDataService.getHistoricalQuotesForPeriod(
                eq("AAPL"), anyLong(), anyLong(), anyString())).thenReturn(mockCandles);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/history/AAPL/period")
                .param("fromTimestamp", "1609459200")
                .param("toTimestamp", "1640995200")
                .param("resolution", "D")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        System.out.println("✓ GET /history/AAPL/period - Success");
    }

    // ===== FX ENDPOINT TESTS =====

    @Test
    @DisplayName("GET /api/v1/market/fx/{from}/{to} - Should return forex rate")
    void testGetFxQuote() throws Exception {
        // Arrange
        Map<String, Object> mockFxData = new HashMap<>();
        mockFxData.put("base", "USD");
        mockFxData.put("EUR", 0.92);

        when(marketDataService.getFxQuote("USD", "EUR")).thenReturn(mockFxData);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/fx/USD/EUR")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        System.out.println("✓ GET /fx/USD/EUR - Success");
    }

    @Test
    @DisplayName("GET /api/v1/market/fx/{from}/{to} - Should return 404 for invalid FX")
    void testGetFxQuote_NotFound() throws Exception {
        // Arrange
        when(marketDataService.getFxQuote("INVALID", "XXX")).thenReturn(Collections.emptyMap());

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/fx/INVALID/XXX")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());

        System.out.println("✓ GET /fx/INVALID/XXX - 404 returned");
    }

    @Test
    @DisplayName("GET /api/v1/market/fx - Should return multiple FX quotes")
    void testGetMultipleFxQuotes() throws Exception {
        // Arrange
        Map<String, Map<String, Object>> mockFxQuotes = new HashMap<>();
        
        when(marketDataService.getMultipleFxQuotes("USD/EUR", "USD/GBP"))
                .thenReturn(mockFxQuotes);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/fx")
                .param("pairs", "USD/EUR")
                .param("pairs", "USD/GBP")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        System.out.println("✓ GET /fx (multiple) - Success");
    }

    // ===== REFRESH ENDPOINT TESTS =====

    @Test
    @DisplayName("POST /api/v1/market/stock/{ticker}/refresh-quote - Should refresh quote")
    void testRefreshQuote() throws Exception {
        // Arrange
        MarketPriceResponseDTO mockResponse = MarketPriceResponseDTO.builder()
                .ticker("INTC")
                .price(new BigDecimal("45.00"))
                .source("YAHOO")
                .capturedAt(LocalDateTime.now())
                .build();

        when(marketDataService.refreshStockQuoteFromYahoo("INTC")).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(post("/api/v1/market/stock/INTC/refresh-quote")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("INTC"));

        verify(marketDataService, times(1)).refreshStockQuoteFromYahoo("INTC");
        System.out.println("✓ POST /stock/INTC/refresh-quote - Success");
    }

    // ===== ERROR HANDLING TESTS =====

    @Test
    @DisplayName("Should return proper error response for invalid parameters")
    void testErrorHandling_InvalidParameters() throws Exception {
        // Act & Assert - Missing required parameter returns 5xx (general exception handler)
        mockMvc.perform(get("/api/v1/market/prices")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is5xxServerError());

        System.out.println("✓ Error handling for invalid parameters - Success");
    }

    // ===== RESPONSE FORMAT TESTS =====

    @Test
    @DisplayName("Should return valid JSON content type")
    void testResponseContentType() throws Exception {
        // Arrange
        MarketPriceResponseDTO mockResponse = MarketPriceResponseDTO.builder()
                .ticker("AAPL")
                .price(new BigDecimal("150.00"))
                .source("YAHOO")
                .capturedAt(LocalDateTime.now())
                .build();

        when(marketDataService.getLatestPrice("AAPL")).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(get("/api/v1/market/price/AAPL"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        System.out.println("✓ Response content type is valid JSON");
    }
}
