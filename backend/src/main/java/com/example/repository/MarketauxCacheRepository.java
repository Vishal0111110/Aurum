package com.example.repository;

import com.example.domain.MarketauxCache;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface MarketauxCacheRepository extends JpaRepository<MarketauxCache, Long> {
    Optional<MarketauxCache> findTopBySymbolsListOrderByLastFetchTimeDesc(String symbolsList);
}
