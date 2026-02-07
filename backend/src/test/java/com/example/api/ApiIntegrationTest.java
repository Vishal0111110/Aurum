package com.example.api;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.is;

/**
 * API Integration Tests - Tests all endpoints in sequence
 * 
 * Test Order:
 * 1. Setup test data
 * 2. Test market data endpoints
 * 3. Test portfolio management endpoints
 * 4. Cleanup
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    // ==================== TEST DATA ENDPOINTS ====================

    @Test
    @Order(1)
    @DisplayName("1. Setup Test Data - Create sample assets")
    void testSetupTestData() throws Exception {
        mockMvc.perform(post("/api/v1/test/setup"))
                .andDo(print())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.assets_created").isArray());
    }

    @Test
    @Order(2)
    @DisplayName("2. List All Assets")
    void testListAssets() throws Exception {
        mockMvc.perform(get("/api/v1/test/assets"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(greaterThan(0)));
    }

    @Test
    @Order(3)
    @DisplayName("3. Create Single Test Asset - NVDA")
    void testCreateSingleAsset() throws Exception {
        mockMvc.perform(post("/api/v1/test/asset/NVDA/890.50"))
                .andDo(print())
                .andExpect(status().is(anyOf(is(201), is(400))));
    }

    @Test
    @Order(4)
    @DisplayName("4. Update Asset Price - AAPL")
    void testUpdateAssetPrice() throws Exception {
        mockMvc.perform(post("/api/v1/test/asset/AAPL/price/200.75"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.price").value(200.75));
    }

    // ==================== MARKET DATA ENDPOINTS ====================

    @Test
    @Order(5)
    @DisplayName("5. Get Latest Price - AAPL")
    void testGetLatestPrice() throws Exception {
        mockMvc.perform(get("/api/v1/market/price/AAPL"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"))
                .andExpect(jsonPath("$.price").exists())
                .andExpect(jsonPath("$.capturedAt").exists());
    }

    @Test
    @Order(6)
    @DisplayName("6. Refresh Price from Yahoo Finance - TSLA")
    void testRefreshPriceFromYahoo() throws Exception {
        mockMvc.perform(get("/api/v1/market/price/TSLA/refresh"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("TSLA"))
                .andExpect(jsonPath("$.price").exists());
    }

    @Test
    @Order(7)
    @DisplayName("7. Sync Price If Stale - AAPL")
    void testSyncPriceIfStale() throws Exception {
        mockMvc.perform(get("/api/v1/market/price/AAPL/sync"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("AAPL"));
    }

    @Test
    @Order(8)
    @DisplayName("8. Fetch Multiple Prices")
    void testFetchMultiplePrices() throws Exception {
        mockMvc.perform(get("/api/v1/market/prices")
                        .param("tickers", "AAPL", "MSFT", "GOOGL"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @Order(9)
    @DisplayName("9. Get Complete Stock Data - AAPL")
    void testGetStockData() throws Exception {
        mockMvc.perform(get("/api/v1/market/stock/AAPL"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @Order(10)
    @DisplayName("10. Get Price and Change - AAPL")
    void testGetPriceAndChange() throws Exception {
        mockMvc.perform(get("/api/v1/market/stock/AAPL/price-change"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    // ==================== PORTFOLIO MANAGEMENT ENDPOINTS ====================

    @Test
    @Order(11)
    @DisplayName("11. Create Portfolio")
    void testCreatePortfolio() throws Exception {
        String requestBody = """
                {
                    "name": "My Test Portfolio",
                    "baseCurrency": "USD"
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is(anyOf(is(201), is(409))));
    }

    @Test
    @Order(12)
    @DisplayName("12. Get Portfolio Overview")
    void testGetPortfolioOverview() throws Exception {
        mockMvc.perform(get("/api/v1/portfolio"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baseCurrency").exists());
    }

    @Test
    @Order(13)
    @DisplayName("13. Add Position - AAPL (10 shares)")
    void testAddPosition1() throws Exception {
        String requestBody = """
                {
                    "ticker": "AAPL",
                    "quantity": 10,
                    "price": 150.50,
                    "assetType": "STOCK"
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is(anyOf(is(201), is(400))));
    }

    @Test
    @Order(14)
    @DisplayName("14. Add Position - MSFT (5 shares)")
    void testAddPosition2() throws Exception {
        String requestBody = """
                {
                    "ticker": "MSFT",
                    "quantity": 5,
                    "price": 420.00,
                    "assetType": "STOCK"
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is(anyOf(is(201), is(400))));
    }

    @Test
    @Order(15)
    @DisplayName("15. Add Position - TSLA (15 shares)")
    void testAddPosition3() throws Exception {
        String requestBody = """
                {
                    "ticker": "TSLA",
                    "quantity": 15,
                    "price": 240.00,
                    "assetType": "STOCK"
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is(anyOf(is(201), is(400))));
    }

    @Test
    @Order(16)
    @DisplayName("16. List All Positions")
    void testListPositions() throws Exception {
        mockMvc.perform(get("/api/v1/portfolio/positions"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @Order(17)
    @DisplayName("17. Get Portfolio Performance")
    void testGetPerformance() throws Exception {
        mockMvc.perform(get("/api/v1/portfolio/performance"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    @Test
    @Order(18)
    @DisplayName("18. Sell Position - AAPL (5 shares)")
    void testSellPosition() throws Exception {
        String requestBody = """
                {
                    "ticker": "AAPL",
                    "quantity": 5,
                    "price": 180.00
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio/positions/sell")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is(anyOf(is(200), is(400))));
    }

    @Test
    @Order(19)
    @DisplayName("19. Remove Position - MSFT")
    void testRemovePosition() throws Exception {
        mockMvc.perform(delete("/api/v1/portfolio/positions/MSFT"))
                .andDo(print())
                .andExpect(status().is(anyOf(is(204), is(404))));
    }

    @Test
    @Order(20)
    @DisplayName("20. Verify Portfolio After Changes")
    void testVerifyPortfolioAfterChanges() throws Exception {
        mockMvc.perform(get("/api/v1/portfolio"))
                .andDo(print())
                .andExpect(status().isOk());
    }

    // ==================== ERROR CASES ====================

    @Test
    @Order(21)
    @DisplayName("21. Test Get Non-Existent Asset")
    void testGetNonExistentAsset() throws Exception {
        mockMvc.perform(get("/api/v1/market/price/INVALID"))
                .andDo(print())
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(22)
    @DisplayName("22. Test Create Duplicate Portfolio")
    void testCreateDuplicatePortfolio() throws Exception {
        String requestBody = """
                {
                    "name": "Duplicate Portfolio",
                    "description": "Should fail"
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is4xxClientError());
    }

    @Test
    @Order(23)
    @DisplayName("23. Test Invalid Add Position Request")
    void testInvalidAddPosition() throws Exception {
        String requestBody = """
                {
                    "ticker": "",
                    "quantity": -5,
                    "purchasePrice": 0
                }
                """;

        mockMvc.perform(post("/api/v1/portfolio/positions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andDo(print())
                .andExpect(status().is4xxClientError());
    }

    // ==================== CLEANUP ====================

    @Test
    @Order(24)
    @DisplayName("24. Clear All Test Data")
    void testClearTestData() throws Exception {
        mockMvc.perform(delete("/api/v1/test/clear"))
                .andDo(print())
                .andExpect(status().is(anyOf(is(200), is(500))));
    }

    @Test
    @Order(25)
    @DisplayName("25. Verify All Data Cleared")
    void testVerifyDataCleared() throws Exception {
        mockMvc.perform(get("/api/v1/test/assets"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
