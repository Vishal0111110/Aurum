package com.example.application.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.*;

/**
 * FinnhubDataProvider - Real-time Financial Data Provider
 * 
 * Features:
 * - Real-time stock prices via Finnhub API (60 calls/min free tier)
 * - Company profile and financial metrics
 * - Stock quote data (current, high, low, open, previous close)
 * - Batch operations for multiple stocks
 * 
 * API Documentation: https://finnhub.io/docs/api
 * 
 * Design Patterns:
 * - Adapter Pattern: Adapts Finnhub API to our domain model
 * 
 * SOLID:
 * - S: Single Responsibility - fetching financial data from Finnhub
 * - O: Open/Closed - can be extended with caching, retry logic, etc.
 * - D: Dependency Inversion - depends on abstractions if needed
 */
@Service
@Slf4j
public class YahooFinanceDataProvider {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String finnhubApiKey;
    private final String finnhubBaseUrl;
    
    public YahooFinanceDataProvider(
            @Value("${finnhub.api.key}") String finnhubApiKey,
            @Value("${finnhub.api.base-url}") String finnhubBaseUrl) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.finnhubApiKey = finnhubApiKey;
        this.finnhubBaseUrl = finnhubBaseUrl;
    }

    /**
     * Fetches current real-time stock price from Finnhub API
     * 
     * @param ticker stock ticker symbol (e.g., "AAPL", "TSLA")
     * @return Optional containing BigDecimal price if found, empty otherwise
     */
    public Optional<BigDecimal> fetchStockPrice(String ticker) {
        log.debug("Fetching stock price for ticker: {}", ticker);
        Optional<BigDecimal> price = fetchFromFinnhub(ticker);
        
        if (price.isPresent()) {
            log.info("Successfully fetched price for {} from Finnhub: ${}", ticker, price.get());
        } else {
            log.warn("No price data available for ticker: {}", ticker);
        }
        
        return price;
    }
    
    /**
     * Fetches real-time stock price from Finnhub API
     * Uses the /quote endpoint which provides current price, high, low, open, etc.
     * 
     * @param ticker stock ticker symbol
     * @return Optional containing price if found, empty otherwise
     */
    private Optional<BigDecimal> fetchFromFinnhub(String ticker) {
        try {
            log.debug("Fetching from Finnhub API: {}", ticker);
            
            String url = String.format("%s/quote?symbol=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            log.debug("Finnhub API URL: {}", url.replaceAll("token=.*", "token=***"));
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No response from Finnhub API for ticker: {}", ticker);
                return Optional.empty();
            }
            
            log.debug("Finnhub API response received for {}: {}", ticker, response);
            
            // Parse JSON response
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            
            if (data == null || !data.containsKey("c")) {
                log.warn("Failed to parse Finnhub response or no price data for ticker: {}. Response: {}", ticker, data);
                return Optional.empty();
            }
            
            // Extract current price from "c" field
            BigDecimal price = parseBigDecimal(data.get("c"));
            
            if (price != null && price.compareTo(BigDecimal.ZERO) > 0) {
                log.info("Finnhub API price for {}: ${}", ticker, price);
                
                // Log additional data if available
                if (log.isDebugEnabled()) {
                    log.debug("Finnhub data - High: {}, Low: {}, Open: {}, PrevClose: {}",
                             data.get("h"), data.get("l"), data.get("o"), data.get("pc"));
                }
                
                return Optional.of(price);
            } else {
                log.warn("Invalid or zero price from Finnhub for ticker: {}", ticker);
                return Optional.empty();
            }
            
        } catch (Exception e) {
            log.error("Error fetching from Finnhub API for {}: {} - {}", ticker, e.getClass().getSimpleName(), e.getMessage(), e);
            return Optional.empty();
        }
    }
    
    /**
     * Helper to parse BigDecimal from various types
     */
    private BigDecimal parseBigDecimal(Object obj) {
        if (obj == null) {
            return null;
        }
        
        try {
            if (obj instanceof Number) {
                return new BigDecimal(obj.toString());
            } else if (obj instanceof String) {
                return new BigDecimal((String) obj);
            } else {
                log.warn("Unexpected type for price: {}", obj.getClass());
                return null;
            }
        } catch (NumberFormatException e) {
            log.warn("Failed to parse price value: {}", obj);
            return null;
        }
    }

    /**
     * Fetches detailed stock information from Finnhub API
     * Includes current price, high, low, open, previous close, and timestamp
     * 
     * @param ticker stock ticker symbol
     * @return Map containing quote data if found, empty otherwise
     */
    public Map<String, Object> fetchStockDetails(String ticker) {
        try {
            log.debug("Fetching detailed stock info for ticker: {}", ticker);
            
            String url = String.format("%s/quote?symbol=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No response from Finnhub API for ticker: {}", ticker);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched stock details for {}", ticker);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch stock details for ticker: {} - {}", ticker, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches multiple stock prices using Finnhub API
     * Note: Each ticker is a separate API call to Finnhub (no batch endpoint)
     * 
     * @param tickers array of stock ticker symbols
     * @return array of BigDecimal prices in same order as input (null if not available)
     */
    public BigDecimal[] fetchMultipleStockPrices(String... tickers) {
        if (tickers == null || tickers.length == 0) {
            log.warn("No tickers provided for multi-fetch");
            return new BigDecimal[0];
        }

        log.debug("Fetching prices for {} tickers from Finnhub", tickers.length);
        BigDecimal[] prices = new BigDecimal[tickers.length];
        
        for (int i = 0; i < tickers.length; i++) {
            Optional<BigDecimal> price = fetchStockPrice(tickers[i]);
            prices[i] = price.orElse(null);
            
            if (prices[i] != null) {
                log.debug("Price for {}: ${}", tickers[i], prices[i]);
            } else {
                log.warn("No price data for ticker: {}", tickers[i]);
            }
        }
        
        log.info("Successfully fetched prices for {} tickers", tickers.length);
        return prices;
    }

    /**
     * Fetches multiple stocks with complete details
     * Note: Each ticker is a separate API call to Finnhub
     * 
     * @param tickers array of stock ticker symbols
     * @return Map of ticker to quote data
     */
    public Map<String, Map<String, Object>> fetchMultipleStockDetails(String... tickers) {
        if (tickers == null || tickers.length == 0) {
            log.warn("No tickers provided for multi-fetch");
            return new HashMap<>();
        }

        log.debug("Fetching detailed info for {} tickers", tickers.length);
        Map<String, Map<String, Object>> results = new HashMap<>();
        
        for (String ticker : tickers) {
            Map<String, Object> details = fetchStockDetails(ticker);
            if (!details.isEmpty()) {
                results.put(ticker, details);
            }
        }
        
        log.info("Successfully fetched details for {} tickers", results.size());
        return results;
    }

    /**
     * Fetches company profile from Finnhub API
     * Includes country, currency, exchange, IPO date, market cap, name, etc.
     * 
     * @param ticker stock ticker symbol
     * @return Map containing company profile data
     */
    public Map<String, Object> fetchCompanyProfile(String ticker) {
        try {
            log.debug("Fetching company profile for ticker: {}", ticker);
            
            String url = String.format("%s/stock/profile2?symbol=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No company profile data for ticker: {}", ticker);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched company profile for {}", ticker);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch company profile for {} - {}", ticker, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches company financial metrics from Finnhub API
     * Includes P/E ratio, market cap, 52-week high/low, beta, etc.
     * 
     * @param ticker stock ticker symbol
     * @return Map containing financial metrics
     */
    public Map<String, Object> fetchFinancialMetrics(String ticker) {
        try {
            log.debug("Fetching financial metrics for ticker: {}", ticker);
            
            String url = String.format("%s/stock/metric?symbol=%s&metric=all&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No financial metrics data for ticker: {}", ticker);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched financial metrics for {}", ticker);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch financial metrics for {} - {}", ticker, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches market news for a specific stock from Finnhub API
     * 
     * @param ticker stock ticker symbol
     * @param from start date (YYYY-MM-DD)
     * @param to end date (YYYY-MM-DD)
     * @return List of news articles
     */
    public List<Map<String, Object>> fetchMarketNews(String ticker, String from, String to) {
        try {
            log.debug("Fetching market news for ticker: {} from {} to {}", ticker, from, to);
            
            String url = String.format("%s/company-news?symbol=%s&from=%s&to=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), from, to, finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No market news data for ticker: {}", ticker);
                return Collections.emptyList();
            }
            
            List<Map<String, Object>> news = objectMapper.readValue(
                response,
                new TypeReference<List<Map<String, Object>>>() {}
            );
            log.info("Successfully fetched {} news articles for {}", news.size(), ticker);
            return news;
            
        } catch (Exception e) {
            log.error("Failed to fetch market news for {} - {}", ticker, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Fetches recommendation trends from Finnhub API
     * Shows analyst buy/hold/sell/strongBuy/strongSell recommendations
     * 
     * @param ticker stock ticker symbol
     * @return List of recommendation trends by period
     */
    public List<Map<String, Object>> fetchRecommendationTrends(String ticker) {
        try {
            log.debug("Fetching recommendation trends for ticker: {}", ticker);
            
            String url = String.format("%s/stock/recommendation?symbol=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No recommendation trends for ticker: {}", ticker);
                return Collections.emptyList();
            }
            
            List<Map<String, Object>> trends = objectMapper.readValue(
                response,
                new TypeReference<List<Map<String, Object>>>() {}
            );
            log.info("Successfully fetched recommendation trends for {}", ticker);
            return trends;
            
        } catch (Exception e) {
            log.error("Failed to fetch recommendation trends for {} - {}", ticker, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Fetches forex exchange rates from Finnhub API
     * 
     * @param from base currency (e.g., "USD")
     * @param to target currency (e.g., "EUR")
     * @return Map containing forex rate data
     */
    public Map<String, Object> fetchForexRate(String from, String to) {
        try {
            log.debug("Fetching forex rate: {} to {}", from, to);
            
            String url = String.format("%s/forex/rates?base=%s&token=%s", 
                                      finnhubBaseUrl, from.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No forex data for {} to {}", from, to);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched forex rate: {} to {}", from, to);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch forex rate {} to {} - {}", from, to, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches peer companies (similar stocks) from Finnhub API
     * 
     * @param ticker stock ticker symbol
     * @return List of peer ticker symbols
     */
    public List<String> fetchPeerCompanies(String ticker) {
        try {
            log.debug("Fetching peer companies for ticker: {}", ticker);
            
            String url = String.format("%s/stock/peers?symbol=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No peer companies data for ticker: {}", ticker);
                return Collections.emptyList();
            }
            
            List<String> peers = objectMapper.readValue(
                response,
                new TypeReference<List<String>>() {}
            );
            log.info("Successfully fetched {} peer companies for {}", peers.size(), ticker);
            return peers;
            
        } catch (Exception e) {
            log.error("Failed to fetch peer companies for {} - {}", ticker, e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * Fetches stock candles (OHLCV data) from Finnhub API
     * 
     * @param ticker stock ticker symbol
     * @param resolution candle resolution (1, 5, 15, 30, 60, D, W, M)
     * @param from unix timestamp
     * @param to unix timestamp
     * @return Map containing candle data (o, h, l, c, v, t arrays)
     */
    public Map<String, Object> fetchStockCandles(String ticker, String resolution, long from, long to) {
        try {
            log.debug("Fetching stock candles for {} with resolution {}", ticker, resolution);
            
            String url = String.format("%s/stock/candle?symbol=%s&resolution=%s&from=%d&to=%d&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), resolution, from, to, finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No candle data for ticker: {}", ticker);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched stock candles for {}", ticker);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch stock candles for {} - {}", ticker, e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches earnings calendar from Finnhub API
     * Shows upcoming and historical earnings dates
     * 
     * @param from start date (YYYY-MM-DD)
     * @param to end date (YYYY-MM-DD)
     * @param ticker optional ticker filter
     * @return Map containing earnings calendar data
     */
    public Map<String, Object> fetchEarningsCalendar(String from, String to, String ticker) {
        try {
            log.debug("Fetching earnings calendar from {} to {}", from, to);
            
            String url;
            if (ticker != null && !ticker.isEmpty()) {
                url = String.format("%s/calendar/earnings?from=%s&to=%s&symbol=%s&token=%s", 
                                   finnhubBaseUrl, from, to, ticker.toUpperCase(), finnhubApiKey);
            } else {
                url = String.format("%s/calendar/earnings?from=%s&to=%s&token=%s", 
                                   finnhubBaseUrl, from, to, finnhubApiKey);
            }
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No earnings calendar data");
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched earnings calendar");
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch earnings calendar - {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    /**
     * Fetches basic financial statements (Income, Balance Sheet, Cash Flow) from Finnhub API
     * 
     * @param ticker stock ticker symbol
     * @param statement type: "bs" (balance sheet), "ic" (income), "cf" (cash flow)
     * @param freq frequency: "annual" or "quarterly"
     * @return Map containing financial statements
     */
    public Map<String, Object> fetchFinancialStatements(String ticker, String statement, String freq) {
        try {
            log.debug("Fetching {} financial statements for {}", statement, ticker);
            
            String url = String.format("%s/stock/financials-reported?symbol=%s&freq=%s&token=%s", 
                                      finnhubBaseUrl, ticker.toUpperCase(), freq, finnhubApiKey);
            
            String response = restTemplate.getForObject(url, String.class);
            
            if (response == null || response.isEmpty()) {
                log.warn("No financial statements for ticker: {}", ticker);
                return Collections.emptyMap();
            }
            
            Map<String, Object> data = objectMapper.readValue(
                response,
                new TypeReference<Map<String, Object>>() {}
            );
            log.info("Successfully fetched financial statements for {}", ticker);
            return data;
            
        } catch (Exception e) {
            log.error("Failed to fetch financial statements for {} - {}", ticker, e.getMessage());
            return Collections.emptyMap();
        }
    }
}
