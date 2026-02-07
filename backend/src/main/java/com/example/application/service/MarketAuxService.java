package com.example.application.service;

import com.example.api.dto.MarketNewsDTO;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.MarketAuxCache;
import com.example.domain.entity.MarketNews;
import com.example.domain.repository.MarketAuxCacheRepository;
import com.example.domain.repository.MarketNewsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MarketAuxService {

    private final MarketAuxCacheRepository marketAuxCacheRepository;
    private final MarketNewsRepository marketNewsRepository;
    private final RestTemplate restTemplate;

    private static final String MARKETAUX_API_URL = "https://api.marketaux.com/v1/news/all";
    private static final String MARKETAUX_API_KEY = "2TeizRpAJ1iiJDM3hiCtdOUOaloyDDi19Pljv0iD";
    private static final int CACHE_HOURS = 12;

    /**
     * Get live news from MarketAux with 2-hour caching
     * Fetches from DB if cache is valid, otherwise fetches from API
     */
    @Transactional
    public List<MarketNewsDTO> getLiveNews(List<String> symbols, Integer limit) {
        if (symbols == null || symbols.isEmpty()) {
            log.warn("No symbols provided for MarketAux news fetch");
            return new ArrayList<>();
        }

        try {
            var cache = marketAuxCacheRepository.findTop1ByOrderByLastFetchTimeDesc();
            if (cache.isPresent() && cache.get().getLastFetchTime() != null) {
                LocalDateTime cutoff = LocalDateTime.now().minusHours(CACHE_HOURS);
                if (cache.get().getLastFetchTime().isAfter(cutoff)) {
                    log.info("Using cached MarketAux news (last fetch: {}).", cache.get().getLastFetchTime());
                    return getStoredNewsBySymbols(symbols, limit);
                }
            }

            String symbolsList = String.join(",", symbols);
            int newsLimit = limit != null ? limit : 10;
            
            // Just fetch from API directly
            String url = String.format("%s?symbols=%s&api_token=%s&limit=%d",
                MARKETAUX_API_URL, symbolsList, MARKETAUX_API_KEY, newsLimit);
            
            log.info("Fetching news from: {}", url);
            
            MarketAuxResponse response = restTemplate.getForObject(url, MarketAuxResponse.class);
            
            if (response == null || response.getData() == null) {
                log.warn("No response from MarketAux API, falling back to stored news");
                return getStoredNewsBySymbols(symbols, limit);
            }
            
            List<MarketNewsDTO> newsList = response.getData().stream()
                .limit(newsLimit)
                .map(this::mapMarketAuxToDTO)
                .collect(Collectors.toList());

            if (newsList.isEmpty()) {
                log.warn("MarketAux returned empty news list, falling back to stored news");
                return getStoredNewsBySymbols(symbols, limit);
            }

            storeNewsInDatabase(newsList);
            updateCache(symbolsList);
            
            log.info("Successfully fetched {} news items from MarketAux", newsList.size());
            return newsList;
            
        } catch (Exception e) {
            log.error("Error fetching live news, falling back to stored news", e);
            return getStoredNewsBySymbols(symbols, limit);
        }
    }

    /**
     * Store news in database
     */
    private void storeNewsInDatabase(List<MarketNewsDTO> newsList) {
        for (MarketNewsDTO newsDTO : newsList) {
            try {
                // Check if already exists
                var existingNews = marketNewsRepository.findBySymbol(newsDTO.getHeadline())
                    .stream()
                    .findFirst();

                if (existingNews.isPresent()) {
                    continue; // Skip duplicates
                }

                MarketNews news = MarketNews.builder()
                    .headline(newsDTO.getHeadline())
                    .summary(newsDTO.getSummary())
                    .source(newsDTO.getSource())
                    .url(newsDTO.getUrl())
                    .publishedAt(newsDTO.getPublishedAt() != null ? newsDTO.getPublishedAt() : LocalDateTime.now())
                    .symbolsJson(JsonMapper.toJson(newsDTO.getSymbols()))
                    .sentiment(newsDTO.getSentiment())
                    .relevanceScore(newsDTO.getRelevanceScore())
                    .build();

                marketNewsRepository.save(news);
                log.debug("Stored news: {}", newsDTO.getHeadline());
            } catch (Exception e) {
                log.warn("Failed to store news item: {}", e.getMessage());
            }
        }
    }

    /**
     * Get stored news by symbols from database
     */
    private List<MarketNewsDTO> getStoredNewsBySymbols(List<String> symbols, Integer limit) {
        List<MarketNewsDTO> allNews = new ArrayList<>();

        for (String symbol : symbols) {
            var news = marketNewsRepository.findBySymbol(symbol);
            allNews.addAll(news.stream()
                .map(this::mapNewsEntityToDTO)
                .collect(Collectors.toList()));
        }

        // Sort by published date and limit
        return allNews.stream()
            .sorted((a, b) -> b.getPublishedAt().compareTo(a.getPublishedAt()))
            .limit(limit != null ? limit : 10)
            .collect(Collectors.toList());
    }

    /**
     * Update cache timestamp
     */
    private void updateCache(String symbols) {
        var existing = marketAuxCacheRepository.findTop1ByOrderByLastFetchTimeDesc();

        MarketAuxCache cache;
        if (existing.isPresent()) {
            cache = existing.get();
            cache.setSymbolsList(symbols);
            cache.setLastFetchTime(LocalDateTime.now());
        } else {
            cache = MarketAuxCache.builder()
                .symbolsList(symbols)
                .lastFetchTime(LocalDateTime.now())
                .build();
        }

        marketAuxCacheRepository.save(cache);
        log.info("Updated cache for symbols: {}", symbols);
    }

    /**
     * Map MarketAux API response to DTO
     */
    private MarketNewsDTO mapMarketAuxToDTO(MarketAuxNews news) {
        LocalDateTime publishedAt = LocalDateTime.now();
        
        // Try to parse the published_at field
        if (news.getPublished_at() != null) {
            try {
                // Handle ISO 8601 format (e.g., "2024-02-03T10:30:45Z")
                if (news.getPublished_at().endsWith("Z")) {
                    ZonedDateTime zdt = ZonedDateTime.parse(news.getPublished_at(), 
                        DateTimeFormatter.ISO_DATE_TIME);
                    publishedAt = zdt.toLocalDateTime();
                } else {
                    publishedAt = LocalDateTime.parse(news.getPublished_at(), 
                        DateTimeFormatter.ISO_DATE_TIME);
                }
            } catch (Exception e) {
                log.debug("Could not parse date: {}, using current time", news.getPublished_at());
                publishedAt = LocalDateTime.now();
            }
        }

        return MarketNewsDTO.builder()
            .headline(news.getHeadline())
            .summary(news.getDescription())
            .source(news.getSource())
            .url(news.getUrl())
            .publishedAt(publishedAt)
            .symbols(news.getEntities() != null ? 
                news.getEntities().stream()
                    .map(Entity::getTicker)
                    .collect(Collectors.toList()) 
                : new ArrayList<>())
            .sentiment(news.getSentiment())
            .relevanceScore(calculateRelevanceScore(news))
            .build();
    }

    /**
     * Map MarketNews entity to DTO
     */
    private MarketNewsDTO mapNewsEntityToDTO(MarketNews news) {
        List<String> symbols = new ArrayList<>();
        try {
            if (news.getSymbolsJson() != null && !news.getSymbolsJson().isEmpty()) {
                // Simple parsing of JSON array string
                String json = news.getSymbolsJson().trim();
                if (json.startsWith("[") && json.endsWith("]")) {
                    // Remove brackets and split
                    String content = json.substring(1, json.length() - 1);
                    if (!content.isEmpty()) {
                        String[] parts = content.split(",");
                        for (String part : parts) {
                            String symbol = part.trim().replaceAll("\"", "");
                            if (!symbol.isEmpty()) {
                                symbols.add(symbol);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse symbols JSON: {}", e.getMessage());
        }

        return MarketNewsDTO.builder()
            .id(news.getId())
            .headline(news.getHeadline())
            .summary(news.getSummary())
            .source(news.getSource())
            .url(news.getUrl())
            .publishedAt(news.getPublishedAt())
            .symbols(symbols)
            .sentiment(news.getSentiment())
            .relevanceScore(news.getRelevanceScore())
            .build();
    }

    /**
     * Calculate relevance score from MarketAux sentiment
     */
    private Integer calculateRelevanceScore(MarketAuxNews news) {
        int score = 50; // base score
        
        if (news.getSentiment() != null) {
            if ("positive".equalsIgnoreCase(news.getSentiment())) {
                score = 75;
            } else if ("negative".equalsIgnoreCase(news.getSentiment())) {
                score = 70;
            }
        }

        return Math.min(score, 100);
    }

    // MarketAux API Response Classes
    public static class MarketAuxResponse {
        private List<MarketAuxNews> data;

        public List<MarketAuxNews> getData() {
            return data;
        }

        public void setData(List<MarketAuxNews> data) {
            this.data = data;
        }
    }

    public static class MarketAuxNews {
        @com.fasterxml.jackson.annotation.JsonProperty("title")
        private String headline;
        private String description;
        private String source;
        private String url;
        @com.fasterxml.jackson.annotation.JsonProperty("published_at")
        private String published_at;
        private String sentiment;
        private List<Entity> entities;

        // No-arg constructor for Jackson
        public MarketAuxNews() {}

        public String getHeadline() { return headline; }
        public void setHeadline(String headline) { this.headline = headline; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public String getPublished_at() { return published_at; }
        public void setPublished_at(String published_at) { this.published_at = published_at; }

        public String getSentiment() { return sentiment; }
        public void setSentiment(String sentiment) { this.sentiment = sentiment; }

        public List<Entity> getEntities() { return entities; }
        public void setEntities(List<Entity> entities) { this.entities = entities; }
    }

    public static class Entity {
        private String ticker;

        // No-arg constructor for Jackson
        public Entity() {}

        public String getTicker() { return ticker; }
        public void setTicker(String ticker) { this.ticker = ticker; }
    }
}
