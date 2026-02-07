package com.example.domain.repository;

import com.example.domain.entity.MarketAuxCache;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MarketAuxCacheRepository extends JpaRepository<MarketAuxCache, Long> {
    Optional<MarketAuxCache> findTop1ByOrderByLastFetchTimeDesc();
}
