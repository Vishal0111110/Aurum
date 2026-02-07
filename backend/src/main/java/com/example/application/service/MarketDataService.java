    /**
     * Fetches historical quotes from cache only (no fallback)
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getHistoricalQuotesFromCache(String ticker, long from, long to, String resolution) {
        String symbol = ticker.toUpperCase(Locale.US);
        String normalizedResolution = (resolution == null || resolution.isBlank()) ? "D" : resolution;
        Optional<MarketHistoryCache> cached = marketHistoryCacheRepository
            .findTopBySymbolAndResolutionOrderByFetchedAtDesc(symbol, normalizedResolution);
        if (cached.isPresent()) {
            MarketHistoryCache cache = cached.get();
            LocalDateTime cutoff = LocalDateTime.now().minusHours(HISTORY_CACHE_HOURS);
            boolean fresh = cache.getFetchedAt().isAfter(cutoff);
            boolean coversRange = cache.getFromTimestamp() <= from && cache.getToTimestamp() >= to;
            if (fresh && coversRange) {
                return JsonMapper.fromJson(cache.getPayloadJson());
            }
        }
        return null;
    }
package com.example.application.service;

import com.example.api.dto.MarketPriceResponseDTO;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.Asset;
import com.example.domain.entity.MarketHistoryCache;
import com.example.domain.entity.PriceSnapshot;
import com.example.domain.exception.AssetNotFoundException;
import com.example.domain.repository.AssetRepository;
import com.example.domain.repository.MarketHistoryCacheRepository;
import com.example.domain.repository.PriceSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * MarketDataService - Manages market price data and snapshots
 * 
 * Design Patterns:
 * - Service Facade: Abstracts market data operations
 * - Strategy Pattern: Supports Finnhub as price source
 * - Cache-Aside: Can be extended with caching
 * 
 * SOLID:
 * - S: Single Responsibility - market data operations only
 * - O: Open/Closed - extensible for new price sources
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MarketDataService {

    private final AssetRepository assetRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final YahooFinanceDataProvider yahooFinanceDataProvider;
    private final MarketHistoryCacheRepository marketHistoryCacheRepository;

    private static final int HISTORY_CACHE_HOURS = 12;

    /**
     * Records a new price snapshot for an asset
     * Creates price history for analytics and current price tracking
     * 
     * @param ticker asset ticker
     * @param price current price
     * @param source data source (YAHOO, CACHE, etc)
     * @return snapshot response
     */
    @Transactional
    public MarketPriceResponseDTO recordPrice(String ticker, BigDecimal price, String source) {
        log.info("Recording price for {}: ${} from {}", ticker, price, source);

        Asset asset = assetRepository.findByTicker(ticker)
            .orElseThrow(() -> new AssetNotFoundException(ticker));

        PriceSnapshot snapshot = PriceSnapshot.builder()
            .asset(asset)
            .price(price)
            .source(source)
            .build();

        PriceSnapshot saved = priceSnapshotRepository.save(snapshot);
        asset.recordPriceSnapshot(saved);

        log.info("Price snapshot recorded for {}", ticker);
        return mapSnapshotToDTO(saved);
    }

    /**
     * Retrieves the latest price for an asset
     * 
     * @param ticker asset ticker
     * @return current price with metadata
     */
    @Transactional(readOnly = true)
    public MarketPriceResponseDTO getLatestPrice(String ticker) {
        log.debug("Fetching latest price for {}", ticker);

        Asset asset = assetRepository.findByTicker(ticker)
            .orElseThrow(() -> new AssetNotFoundException(ticker));

        PriceSnapshot snapshot = priceSnapshotRepository.findLatestByAssetId(asset.getId())
            .orElseThrow(() -> new AssetNotFoundException(
                "No price data available for asset: " + ticker));

        return mapSnapshotToDTO(snapshot);
    }

    /**
     * Checks if price is stale (older than 1 hour)
     * 
     * @param ticker asset ticker
     * @return true if price is older than 1 hour
     */
    @Transactional(readOnly = true)
    public boolean isPriceStale(String ticker) {
        log.debug("Checking if price is stale for {}", ticker);

        return priceSnapshotRepository.findLatestByTicker(ticker)
            .map(snapshot -> snapshot.isStale(3600)) // 1 hour = 3600 seconds
            .orElse(true);
    }

    /**
     * Helper: Maps PriceSnapshot entity to DTO
     */
    private MarketPriceResponseDTO mapSnapshotToDTO(PriceSnapshot snapshot) {
        return MarketPriceResponseDTO.builder()
            .ticker(snapshot.getAsset().getTicker())
            .price(snapshot.getPrice())
            .source(snapshot.getSource())
            .capturedAt(snapshot.getCapturedAt())
            .ageInSeconds(snapshot.getAgeInSeconds())
            .isStale(snapshot.isStale(3600))
            .build();
    }

    /**
     * Fetches current price from Yahoo Finance and records it
     * Creates asset if it doesn't exist
     * 
     * @param ticker asset ticker symbol
     * @return market price response with latest data
     */
    @Transactional
    public MarketPriceResponseDTO fetchAndRecordFromYahooFinance(String ticker) {
        log.info("Fetching price from Yahoo Finance for ticker: {}", ticker);

        Optional<BigDecimal> priceOptional = yahooFinanceDataProvider.fetchStockPrice(ticker);
        
        if (priceOptional.isPresent()) {
            // Create asset if it doesn't exist
            Asset asset = assetRepository.findByTicker(ticker)
                .orElseGet(() -> createAsset(ticker));
            
            PriceSnapshot snapshot = PriceSnapshot.builder()
                .asset(asset)
                .price(priceOptional.get())
                .source("YAHOO")
                .build();

            PriceSnapshot saved = priceSnapshotRepository.save(snapshot);
            asset.recordPriceSnapshot(saved);

            log.info("Price snapshot recorded for {}", ticker);
            return mapSnapshotToDTO(saved);
        } else {
            throw new AssetNotFoundException("Failed to fetch price from Yahoo Finance for: " + ticker);
        }
    }
    
    /**
     * Creates a new asset with default values
     */
    private Asset createAsset(String ticker) {
        log.info("Creating new asset: {}", ticker);
        
        Asset asset = new Asset();
        asset.setTicker(ticker);
        asset.setAssetType(Asset.AssetType.STOCK);
        asset.setCurrency("USD");
        
        return assetRepository.save(asset);
    }

    /**
     * Fetches and records price only if current price is stale
     * 
     * @param ticker asset ticker symbol
     * @return market price response (either latest cached or newly fetched)
     */
    @Transactional
    public MarketPriceResponseDTO fetchIfStaleFromYahooFinance(String ticker) {
        log.info("Checking if price is stale for ticker: {}", ticker);

        if (isPriceStale(ticker)) {
            log.info("Price is stale, fetching fresh data from Yahoo Finance for: {}", ticker);
            return fetchAndRecordFromYahooFinance(ticker);
        } else {
            log.debug("Price is fresh, returning cached data for: {}", ticker);
            return getLatestPrice(ticker);
        }
    }

    /**
     * Fetches and records multiple stock prices in a single request
     * Efficient for bulk price updates
     * 
     * @param tickers array of ticker symbols
     * @return map of ticker to price response
     */
    @Transactional
    public Map<String, MarketPriceResponseDTO> fetchAndRecordMultipleFromYahoo(String... tickers) {
        log.info("Fetching and recording prices for {} tickers from Yahoo Finance", tickers.length);
        Map<String, MarketPriceResponseDTO> results = new HashMap<>();
        
        BigDecimal[] prices = yahooFinanceDataProvider.fetchMultipleStockPrices(tickers);
        
        for (int i = 0; i < tickers.length; i++) {
            if (prices[i] != null) {
                try {
                    MarketPriceResponseDTO response = recordPrice(tickers[i], prices[i], "YAHOO");
                    results.put(tickers[i], response);
                } catch (Exception e) {
                    log.warn("Failed to record price for {}: {}", tickers[i], e.getMessage());
                }
            }
        }
        
        return results;
    }

    /**
     * Fetches stock with complete information from Finnhub
     * 
     * @param ticker stock ticker symbol
     * @return Map containing comprehensive stock quote data
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getCompleteStockData(String ticker) {
        log.debug("Fetching complete stock data for: {}", ticker);
        return yahooFinanceDataProvider.fetchStockDetails(ticker);
    }

    /**
     * Fetches stock price and change information from Finnhub
     * 
     * @param ticker stock ticker symbol
     * @return map with current price, high, low, open, previous close
     */
    @Transactional(readOnly = true)
    public Map<String, BigDecimal> getStockPriceAndChange(String ticker) {
        log.debug("Fetching price and change for: {}", ticker);
        Map<String, Object> stockData = yahooFinanceDataProvider.fetchStockDetails(ticker);
        
        Map<String, BigDecimal> result = new HashMap<>();
        if (!stockData.isEmpty()) {
            // Finnhub quote fields: c (current), h (high), l (low), o (open), pc (previous close)
            if (stockData.get("c") != null) {
                result.put("price", new BigDecimal(stockData.get("c").toString()));
            }
            if (stockData.get("pc") != null && stockData.get("c") != null) {
                BigDecimal current = new BigDecimal(stockData.get("c").toString());
                BigDecimal previous = new BigDecimal(stockData.get("pc").toString());
                BigDecimal change = current.subtract(previous);
                BigDecimal changePercent = change.divide(previous, 4, java.math.RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
                result.put("change", change);
                result.put("changePercent", changePercent);
            }
        }
        return result;
    }

    /**
     * Fetches stock financial metrics from Finnhub (PE ratio, market cap, etc.)
     * 
     * @param ticker stock ticker symbol
     * @return map with PE, market cap, 52-week high/low, and other metrics
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getStockStatistics(String ticker) {
        log.debug("Fetching statistics for: {}", ticker);
        return yahooFinanceDataProvider.fetchFinancialMetrics(ticker);
    }

    /**
     * Fetches company profile from Finnhub (country, industry, IPO, logo, etc.)
     * 
     * @param ticker stock ticker symbol
     * @return map with company profile details
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getStockDividend(String ticker) {
        log.debug("Fetching dividend info for: {}", ticker);
        return yahooFinanceDataProvider.fetchCompanyProfile(ticker);
    }

    /**
     * Placeholder for historical quotes (Finnhub uses candle data instead)
     * Use fetchStockCandles for OHLCV data
     * 
     * @param ticker stock ticker symbol
     * @return empty list (use fetchStockCandles instead)
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getHistoricalQuotes(String ticker) {
        log.debug("Historical quotes requested for: {} - use fetchStockCandles instead", ticker);
        return Collections.emptyList();
    }

    /**
     * Fetches stock candles (OHLCV) for custom date range from Finnhub
     * 
     * @param ticker stock ticker symbol
     * @param from start timestamp (unix)
     * @param to end timestamp (unix)
     * @param resolution D for daily, W for weekly, M for monthly
     * @return map with candle data (o, h, l, c, v, t arrays)
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getHistoricalQuotesForPeriod(String ticker, long from, long to, String resolution) {
        String symbol = ticker.toUpperCase(Locale.US);
        String normalizedResolution = (resolution == null || resolution.isBlank()) ? "D" : resolution;
        log.debug("Fetching candles for {} from {} to {} ({})", symbol, from, to, normalizedResolution);

        Optional<MarketHistoryCache> cached = marketHistoryCacheRepository
            .findTopBySymbolAndResolutionOrderByFetchedAtDesc(symbol, normalizedResolution);

        if (cached.isPresent()) {
            MarketHistoryCache cache = cached.get();
            LocalDateTime cutoff = LocalDateTime.now().minusHours(HISTORY_CACHE_HOURS);
            boolean fresh = cache.getFetchedAt().isAfter(cutoff);
            boolean coversRange = cache.getFromTimestamp() <= from && cache.getToTimestamp() >= to;
            if (fresh && coversRange) {
                log.info("Using cached candles for {} ({})", symbol, normalizedResolution);
                return JsonMapper.fromJson(cache.getPayloadJson());
            }
        }

        Map<String, Object> response = yahooFinanceDataProvider.fetchStockCandles(symbol, normalizedResolution, from, to);
        if (response == null || response.isEmpty()) {
            if (cached.isPresent()) {
                log.warn("Candle API returned empty; serving cached data for {} ({})", symbol, normalizedResolution);
                return JsonMapper.fromJson(cached.get().getPayloadJson());
            }
            return Collections.emptyMap();
        }

        MarketHistoryCache cache = cached.orElseGet(MarketHistoryCache::new);
        cache.setSymbol(symbol);
        cache.setResolution(normalizedResolution);
        cache.setFromTimestamp(from);
        cache.setToTimestamp(to);
        cache.setPayloadJson(JsonMapper.toJson(response));
        cache.setFetchedAt(LocalDateTime.now());
        marketHistoryCacheRepository.save(cache);

        return response;
    }

    /**
     * Fetches forex rates from Finnhub
     * 
     * @param from base currency (e.g., "USD")
     * @param to target currency (e.g., "EUR")
     * @return map containing forex rate data
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getFxQuote(String from, String to) {
        log.debug("Fetching FX quote for: {} to {}", from, to);
        return yahooFinanceDataProvider.fetchForexRate(from, to);
    }

    /**
     * Fetches multiple forex rates from Finnhub
     * 
     * @param pairs array of currency pairs (e.g., ["USD/EUR", "USD/GBP"])
     * @return map of pair to forex rate data
     */
    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> getMultipleFxQuotes(String... pairs) {
        log.debug("Fetching {} FX quotes", pairs.length);
        Map<String, Map<String, Object>> results = new HashMap<>();
        
        for (String pair : pairs) {
            String[] parts = pair.split("/");
            if (parts.length == 2) {
                Map<String, Object> rate = yahooFinanceDataProvider.fetchForexRate(parts[0], parts[1]);
                if (!rate.isEmpty()) {
                    results.put(pair, rate);
                }
            }
        }
        
        return results;
    }

    /**
     * Refreshes quote data from Finnhub and records snapshot
     * 
     * @param ticker stock ticker symbol
     * @return refreshed market price response
     */
    @Transactional
    public MarketPriceResponseDTO refreshStockQuoteFromYahoo(String ticker) {
        log.info("Refreshing real-time quote data for: {}", ticker);
        Optional<BigDecimal> price = yahooFinanceDataProvider.fetchStockPrice(ticker);
        
        if (price.isPresent()) {
            return recordPrice(ticker, price.get(), "FINNHUB");
        }
        throw new AssetNotFoundException("Failed to refresh quote from Finnhub for: " + ticker);
    }
}

