package com.example.repository;

import com.example.domain.MarketHistoryCache;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface MarketHistoryCacheRepository extends JpaRepository<MarketHistoryCache, Long> {
    Optional<MarketHistoryCache> findTopBySymbolAndResolutionAndFromTimestampAndToTimestampOrderByFetchedAtDesc(
        String symbol, String resolution, Long fromTimestamp, Long toTimestamp);
    List<MarketHistoryCache> findBySymbolAndResolution(String symbol, String resolution);
}
