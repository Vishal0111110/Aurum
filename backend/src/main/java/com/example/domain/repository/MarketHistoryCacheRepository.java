package com.example.domain.repository;

import com.example.domain.entity.MarketHistoryCache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MarketHistoryCacheRepository extends JpaRepository<MarketHistoryCache, Long> {
    Optional<MarketHistoryCache> findTopBySymbolAndResolutionOrderByFetchedAtDesc(String symbol, String resolution);
}
