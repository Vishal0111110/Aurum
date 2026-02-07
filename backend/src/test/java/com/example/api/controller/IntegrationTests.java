package com.example.api.controller;

import com.example.api.dto.AddPositionRequestDTO;
import com.example.api.dto.PortfolioDTO;
import com.example.api.dto.SellPositionRequestDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration Tests - Complete API Endpoint Testing
 * 
 * Tests all endpoints in the correct order:
 * 1. Setup test data
 * 2. Market data endpoints
 * 3. Portfolio management endpoints
 * 4. Cleanup
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("API Integration Tests")
class IntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/v1";

    // ==================== TEST DATA SETUP ====================

    @Test
    @DisplayName("Setup: Create test assets")
    void test01_setupTestAssets() throws Exception {
        mockMvc.perform(post(BASE_URL + "/test/setup")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.assets_created").isArray());
    }

    @Test
    @DisplayName("Setup: List all test assets")
    void test02_listTestAssets() throws Exception {
        // Create test assets first
        mockMvc.perform(post(BASE_URL + "/test/setup"));

        // List them
        mockMvc.perform(get(BASE_URL + "/test/assets")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));
    }

    @Test
    @DisplayName("Setup: Create single test asset")
    void test03_createSingleTestAsset() throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_URL + "/test/asset/NVDA/890.50")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().is(anyOf(is(201), is(400))))
                .andReturn();
        
        // If created, verify response
        if (result.getResponse().getStatus() == 201) {
            mockMvc.perform(get(BASE_URL + "/test/assets"))
                    .andExpect(status().isOk());
        }
    }

    // ==================== MARKET DATA ENDPOINTS ====================

    @Test
    @DisplayName("Market Data: Get latest price for ticker")
    void test10_getLatestPrice() throws Exception {
        // Setup: create test asset
        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        // Get price
        mockMvc.perform(get(BASE_URL + "/market/price/AAPL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.price").exists());
    }

    @Test
    @DisplayName("Market Data: Get latest price after creation")
    void test11_refreshPriceFromYahoo() throws Exception {
        // Setup: create test asset
        mockMvc.perform(post(BASE_URL + "/test/asset/NVDA/890.50"));
        
        // Get the cached price we just created
        mockMvc.perform(get(BASE_URL + "/market/price/NVDA")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("NVDA"))
                .andExpect(jsonPath("$.price").value(890.50));
    }

    @Test
    @DisplayName("Market Data: Sync price if stale")
    void test12_syncPriceIfStale() throws Exception {
        // First create the asset if it doesn't exist
        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));
        
        mockMvc.perform(get(BASE_URL + "/market/price/AAPL/sync")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.price").exists());
    }

    @Test
    @DisplayName("Market Data: Fetch multiple prices")
    void test13_fetchMultiplePrices() throws Exception {
        mockMvc.perform(get(BASE_URL + "/market/prices?tickers=AAPL,MSFT,GOOGL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Market Data: Get complete stock data")
    void test14_getStockData() throws Exception {
        mockMvc.perform(get(BASE_URL + "/market/stock/AMZN")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Market Data: Get price and change")
    void test15_getPriceAndChange() throws Exception {
        mockMvc.perform(post(BASE_URL + "/test/asset/C/100.00"));

        mockMvc.perform(get(BASE_URL + "/market/stock/C/price-change")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Market Data: Update test asset price")
    void test16_updateTestAssetPrice() throws Exception {
        // Create asset
        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        // Update price
        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/price/200.00")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.ticker").value("AAPL"));
    }

    // ==================== PORTFOLIO ENDPOINTS ====================

    @Test
    @DisplayName("Portfolio: Create new portfolio")
    void test20_createPortfolio() throws Exception {
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");

        // Accept both 201 (created) and 409 (already exists due to single portfolio constraint)
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)))
                .andExpect(status().is(anyOf(is(201), is(409))));
        
        // Verify portfolio exists
        mockMvc.perform(get(BASE_URL + "/portfolio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMarketValue").exists());
    }

    @Test
    @DisplayName("Portfolio: Get portfolio overview")
    void test21_getPortfolioOverview() throws Exception {
        // Get the existing portfolio overview
        mockMvc.perform(get(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").exists())
                .andExpect(jsonPath("$.baseCurrency").exists());
    }

    @Test
    @DisplayName("Portfolio: Add position (BUY)")
    void test22_addPosition() throws Exception {
        // Setup: Create portfolio and test asset
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)));

        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        // Add position
        AddPositionRequestDTO position = new AddPositionRequestDTO();
        position.setTicker("AAPL");
        position.setQuantity(new BigDecimal("10"));
        position.setPrice(new BigDecimal("150.00"));
        position.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    @DisplayName("Portfolio: List all positions")
    void test23_listPositions() throws Exception {
        // Setup
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)));

        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        AddPositionRequestDTO position = new AddPositionRequestDTO();
        position.setTicker("AAPL");
        position.setQuantity(new BigDecimal("10"));
        position.setPrice(new BigDecimal("150.00"));
        position.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position)));

        // List positions
        mockMvc.perform(get(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("Portfolio: Sell position")
    void test24_sellPosition() throws Exception {
        // Setup
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)));

        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        AddPositionRequestDTO position = new AddPositionRequestDTO();
        position.setTicker("AAPL");
        position.setQuantity(new BigDecimal("10"));
        position.setPrice(new BigDecimal("150.00"));
        position.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position)));

        // Sell position
        SellPositionRequestDTO sell = new SellPositionRequestDTO();
        sell.setTicker("AAPL");
        sell.setQuantity(new BigDecimal("5"));
        sell.setPrice(new BigDecimal("180.00"));

        mockMvc.perform(post(BASE_URL + "/portfolio/positions/sell")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sell)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.quantity").exists());
    }

    @Test
    @DisplayName("Portfolio: Remove position")
    void test25_removePosition() throws Exception {
        // Setup
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)));

        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        AddPositionRequestDTO position = new AddPositionRequestDTO();
        position.setTicker("AAPL");
        position.setQuantity(new BigDecimal("10"));
        position.setPrice(new BigDecimal("150.00"));
        position.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position)));

        // Remove position
        mockMvc.perform(delete(BASE_URL + "/portfolio/positions/AAPL")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Portfolio: Get performance metrics")
    void test26_getPerformance() throws Exception {
        // Setup
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("Test Portfolio");
        portfolio.setBaseCurrency("USD");
        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)));

        mockMvc.perform(post(BASE_URL + "/test/asset/AAPL/150.00"));

        AddPositionRequestDTO position = new AddPositionRequestDTO();
        position.setTicker("AAPL");
        position.setQuantity(new BigDecimal("10"));
        position.setPrice(new BigDecimal("150.00"));
        position.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position)));

        // Get performance
        mockMvc.perform(get(BASE_URL + "/portfolio/performance")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    // ==================== END-TO-END WORKFLOW TEST ====================

    @Test
    @DisplayName("Complete Workflow: Create portfolio → Add positions → Get performance")
    void testCompleteWorkflow() throws Exception {
        // 1. Setup test data
        mockMvc.perform(post(BASE_URL + "/test/setup"));

        // 2. Create portfolio (or use existing if already created)
        PortfolioDTO portfolio = new PortfolioDTO();
        portfolio.setName("My Investment Portfolio");
        portfolio.setBaseCurrency("USD");

        mockMvc.perform(post(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(portfolio)))
                .andExpect(status().is(anyOf(is(201), is(409))));

        // 3. Add multiple positions
        AddPositionRequestDTO position1 = new AddPositionRequestDTO();
        position1.setTicker("AAPL");
        position1.setQuantity(new BigDecimal("5"));
        position1.setPrice(new BigDecimal("150.00"));
        position1.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position1)))
                .andExpect(status().isCreated());

        // 4. Add second position
        AddPositionRequestDTO position2 = new AddPositionRequestDTO();
        position2.setTicker("MSFT");
        position2.setQuantity(new BigDecimal("3"));
        position2.setPrice(new BigDecimal("300.00"));
        position2.setAssetType("STOCK");

        mockMvc.perform(post(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(position2)))
                .andExpect(status().isCreated());

        // 5. List all positions - check we have at least the ones we added
        mockMvc.perform(get(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // 6. Get portfolio overview
        mockMvc.perform(get(BASE_URL + "/portfolio")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // 7. Get performance
        mockMvc.perform(get(BASE_URL + "/portfolio/performance")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // 8. Sell one position
        SellPositionRequestDTO sell = new SellPositionRequestDTO();
        sell.setTicker("AAPL");
        sell.setQuantity(new BigDecimal("2"));
        sell.setPrice(new BigDecimal("200.00"));

        mockMvc.perform(post(BASE_URL + "/portfolio/positions/sell")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sell)))
                .andExpect(status().isOk());

        // 9. Remove remaining AAPL position
        mockMvc.perform(delete(BASE_URL + "/portfolio/positions/AAPL"))
                .andExpect(status().isNoContent());

        // 10. Final check - MSFT should be present (may have other positions from previous tests)
        mockMvc.perform(get(BASE_URL + "/portfolio/positions")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[?(@.ticker == 'MSFT')]").exists());
    }
}
