package com.example.application.service;

import com.example.api.dto.MarketNewsDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

/**
 * FinnhubNewsProvider - Fetches company news from Finnhub API
 * 
 * API Documentation: https://finnhub.io/docs/api/company-news
 * Endpoint: GET /company-news?symbol={symbol}&from={from}&to={to}
 * 
 * Free Tier: 1 year of historical news and new updates
 */
@Service
@Slf4j
public class FinnhubNewsProvider {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String finnhubApiKey;
    private final String finnhubBaseUrl;

    public FinnhubNewsProvider(
            @Value("${finnhub.api.key}") String finnhubApiKey,
            @Value("${finnhub.api.base-url}") String finnhubBaseUrl) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.finnhubApiKey = finnhubApiKey;
        this.finnhubBaseUrl = finnhubBaseUrl;
    }

    /**
     * Fetches company news from Finnhub API
     * 
     * @param symbol stock ticker symbol (e.g., "AAPL")
     * @param from start date (YYYY-MM-DD)
     * @param to end date (YYYY-MM-DD)
     * @return list of news DTOs
     */
    public List<MarketNewsDTO> fetchCompanyNews(String symbol, String from, String to) {
        try {
            log.info("Fetching company news for {} from {} to {}", symbol, from, to);

            String url = String.format("%s/company-news?symbol=%s&from=%s&to=%s&token=%s",
                    finnhubBaseUrl, symbol.toUpperCase(), from, to, finnhubApiKey);

            String response = restTemplate.getForObject(url, String.class);

            if (response == null || response.isEmpty()) {
                log.warn("No response from Finnhub API for symbol: {}", symbol);
                return Collections.emptyList();
            }

            // Parse JSON array response
            List<Map<String, Object>> newsArray = objectMapper.readValue(
                response,
                new TypeReference<List<Map<String, Object>>>() {}
            );

            return newsArray.stream()
                    .map(item -> mapToNewsDTO(item, symbol))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error fetching news from Finnhub for {}: {}", symbol, e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * Maps Finnhub news item to MarketNewsDTO
     * 
     * Finnhub response structure:
     * {
     *   "category": "company news",
     *   "datetime": 1621019400,
     *   "headline": "Sample headline",
     *   "id": 12345,
     *   "image": "https://...",
     *   "related": "AAPL",
     *   "source": "Yahoo",
     *   "summary": "News summary...",
     *   "url": "https://..."
     * }
     */
    private MarketNewsDTO mapToNewsDTO(Map<String, Object> item, String symbol) {
        try {
            String headline = (String) item.get("headline");
            String summary = (String) item.get("summary");
            String source = (String) item.get("source");
            String url = (String) item.get("url");
            Object datetimeObj = item.get("datetime");
            String related = (String) item.get("related");

            if (headline == null || headline.isEmpty()) {
                return null;
            }

            // Convert Unix timestamp to LocalDateTime
            LocalDateTime publishedAt = null;
            if (datetimeObj instanceof Number) {
                long timestamp = ((Number) datetimeObj).longValue();
                publishedAt = LocalDateTime.ofInstant(
                        Instant.ofEpochSecond(timestamp),
                        ZoneId.systemDefault()
                );
            }

            // Build symbols list
            List<String> symbols = new ArrayList<>();
            if (related != null && !related.isEmpty()) {
                symbols.add(related);
            } else {
                symbols.add(symbol);
            }

            return MarketNewsDTO.builder()
                    .headline(headline)
                    .summary(summary != null ? summary : "")
                    .source(source != null ? source : "Finnhub")
                    .url(url)
                    .publishedAt(publishedAt)
                    .symbols(symbols)
                    .sentiment(null) // Finnhub doesn't provide sentiment in free tier
                    .relevanceScore(100) // Default relevance
                    .build();

        } catch (Exception e) {
            log.warn("Error mapping Finnhub news item: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Fetches recent company news (last N days)
     * 
     * @param symbol stock ticker symbol
     * @param days number of days to look back
     * @return list of news DTOs
     */
    public List<MarketNewsDTO> fetchRecentNews(String symbol, int days) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusDays(days);
        
        String fromStr = from.toLocalDate().toString();
        String toStr = now.toLocalDate().toString();
        
        return fetchCompanyNews(symbol, fromStr, toStr);
    }
}
