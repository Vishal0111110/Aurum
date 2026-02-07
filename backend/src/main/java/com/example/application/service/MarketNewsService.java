package com.example.application.service;

import com.example.api.dto.MarketNewsDTO;
import com.example.api.dto.MarketReportDTO;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.MarketNews;
import com.example.domain.entity.MarketReport;
import com.example.domain.repository.MarketNewsRepository;
import com.example.domain.repository.MarketReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MarketNewsService {

    private final MarketNewsRepository marketNewsRepository;
    private final MarketReportRepository marketReportRepository;
    private final FinnhubNewsProvider finnhubNewsProvider;
    private final MarketAuxService marketAuxService;

    private static final List<String> DEFAULT_MARKET_NEWS_SYMBOLS = List.of(
        "AAPL", "MSFT", "NVDA", "AMZN", "TSLA", "SPY", "QQQ"
    );

    @Transactional(readOnly = true)
    public List<MarketNewsDTO> getRecentNews(Integer hours) {
        LocalDateTime after = LocalDateTime.now().minusHours(hours == null ? 24 : hours);
        List<MarketNewsDTO> stored = marketNewsRepository.findByPublishedAtAfterOrderByPublishedAtDesc(after)
            .stream()
            .map(this::mapNews)
            .collect(Collectors.toList());

        if (!stored.isEmpty()) {
            return stored;
        }

        log.info("No stored news found. Falling back to MarketAux live feed.");
        return marketAuxService.getLiveNews(DEFAULT_MARKET_NEWS_SYMBOLS, 20);
    }

    @Transactional(readOnly = true)
    public List<MarketNewsDTO> getNewsBySymbol(String symbol) {
        return marketNewsRepository.findBySymbol(symbol.toUpperCase())
            .stream()
            .map(this::mapNews)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MarketNewsDTO> getLatestNews() {
        List<MarketNewsDTO> stored = marketNewsRepository.findTop20ByOrderByPublishedAtDesc()
            .stream()
            .map(this::mapNews)
            .collect(Collectors.toList());

        if (!stored.isEmpty()) {
            return stored;
        }

        log.info("No stored news found. Falling back to MarketAux live feed.");
        return marketAuxService.getLiveNews(DEFAULT_MARKET_NEWS_SYMBOLS, 20);
    }

    @Transactional
    public MarketNewsDTO createNews(MarketNewsDTO request) {
        MarketNews news = MarketNews.builder()
            .headline(request.getHeadline())
            .summary(request.getSummary())
            .source(request.getSource())
            .url(request.getUrl())
            .publishedAt(request.getPublishedAt() == null ? LocalDateTime.now() : request.getPublishedAt())
            .symbolsJson(JsonMapper.toJson(request.getSymbols()))
            .sentiment(request.getSentiment())
            .relevanceScore(request.getRelevanceScore())
            .build();
        return mapNews(marketNewsRepository.save(news));
    }

    @Transactional(readOnly = true)
    public List<MarketReportDTO> getReportsBySymbol(String symbol) {
        return marketReportRepository.findBySymbolOrderByGeneratedAtDesc(symbol.toUpperCase())
            .stream()
            .map(this::mapReport)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MarketReportDTO> getLatestReports() {
        return marketReportRepository.findTop10ByOrderByGeneratedAtDesc()
            .stream()
            .map(this::mapReport)
            .collect(Collectors.toList());
    }

    @Transactional
    public MarketReportDTO createReport(MarketReportDTO request) {
        MarketReport report = MarketReport.builder()
            .title(request.getTitle())
            .reportType(request.getReportType())
            .content(request.getContent())
            .symbol(request.getSymbol())
            .generatedAt(request.getGeneratedAt() == null ? LocalDateTime.now() : request.getGeneratedAt())
            .analyst(request.getAnalyst())
            .rating(request.getRating())
            .priceTarget(request.getPriceTarget())
            .build();
        return mapReport(marketReportRepository.save(report));
    }

    /**
     * Fetches and stores news from Finnhub for a specific symbol
     * 
     * @param symbol stock ticker symbol
     * @param days number of days to look back (default 7)
     * @return list of news DTOs
     */
    @Transactional
    public List<MarketNewsDTO> fetchAndStoreNewsFromFinnhub(String symbol, Integer days) {
        int lookbackDays = days != null ? days : 7;
        log.info("Fetching news from Finnhub for {} (last {} days)", symbol, lookbackDays);
        
        List<MarketNewsDTO> newsList = finnhubNewsProvider.fetchRecentNews(symbol, lookbackDays);
        
        // Store in database
        for (MarketNewsDTO newsDTO : newsList) {
            try {
                MarketNews news = MarketNews.builder()
                    .headline(newsDTO.getHeadline())
                    .summary(newsDTO.getSummary())
                    .source(newsDTO.getSource())
                    .url(newsDTO.getUrl())
                    .publishedAt(newsDTO.getPublishedAt())
                    .symbolsJson(JsonMapper.toJson(newsDTO.getSymbols()))
                    .sentiment(newsDTO.getSentiment())
                    .relevanceScore(newsDTO.getRelevanceScore())
                    .build();
                marketNewsRepository.save(news);
            } catch (Exception e) {
                log.warn("Failed to store news item: {}", e.getMessage());
            }
        }
        
        log.info("Stored {} news items for {}", newsList.size(), symbol);
        return newsList;
    }

    /**
     * Fetches news from Finnhub by date range
     * 
     * @param symbol stock ticker symbol
     * @param from start date (YYYY-MM-DD)
     * @param to end date (YYYY-MM-DD)
     * @return list of news DTOs
     */
    @Transactional
    public List<MarketNewsDTO> fetchNewsFromFinnhubByDateRange(String symbol, String from, String to) {
        log.info("Fetching news from Finnhub for {} from {} to {}", symbol, from, to);
        
        List<MarketNewsDTO> newsList = finnhubNewsProvider.fetchCompanyNews(symbol, from, to);
        
        // Store in database
        for (MarketNewsDTO newsDTO : newsList) {
            try {
                MarketNews news = MarketNews.builder()
                    .headline(newsDTO.getHeadline())
                    .summary(newsDTO.getSummary())
                    .source(newsDTO.getSource())
                    .url(newsDTO.getUrl())
                    .publishedAt(newsDTO.getPublishedAt())
                    .symbolsJson(JsonMapper.toJson(newsDTO.getSymbols()))
                    .sentiment(newsDTO.getSentiment())
                    .relevanceScore(newsDTO.getRelevanceScore())
                    .build();
                marketNewsRepository.save(news);
            } catch (Exception e) {
                log.warn("Failed to store news item: {}", e.getMessage());
            }
        }
        
        log.info("Stored {} news items for {}", newsList.size(), symbol);
        return newsList;
    }

    private MarketNewsDTO mapNews(MarketNews news) {
        return MarketNewsDTO.builder()
            .id(news.getId())
            .headline(news.getHeadline())
            .summary(news.getSummary())
            .source(news.getSource())
            .url(news.getUrl())
            .publishedAt(news.getPublishedAt())
            .symbols(JsonMapper.fromJsonToList(news.getSymbolsJson()))
            .sentiment(news.getSentiment())
            .relevanceScore(news.getRelevanceScore())
            .build();
    }

    private MarketReportDTO mapReport(MarketReport report) {
        return MarketReportDTO.builder()
            .id(report.getId())
            .title(report.getTitle())
            .reportType(report.getReportType())
            .content(report.getContent())
            .symbol(report.getSymbol())
            .generatedAt(report.getGeneratedAt())
            .analyst(report.getAnalyst())
            .rating(report.getRating())
            .priceTarget(report.getPriceTarget())
            .build();
    }
}
