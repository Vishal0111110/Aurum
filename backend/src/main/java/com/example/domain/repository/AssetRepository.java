package com.example.domain.repository;

import com.example.domain.entity.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * AssetRepository - Data Access for Asset Entities
 * 
 * Design Pattern: Repository Pattern
 * - Abstracts asset persistence
 * - Provides ticker-based lookups
 * - Supports type-based filtering
 */
@Repository
public interface AssetRepository extends JpaRepository<Asset, Long> {

    /**
     * Finds asset by ticker symbol (unique constraint).
     * Optimized with eager loading of price snapshots.
     */
    @Query("SELECT a FROM Asset a " +
           "LEFT JOIN FETCH a.priceSnapshots ps " +
           "WHERE a.ticker = :ticker")
    Optional<Asset> findByTicker(@Param("ticker") String ticker);

    /**
     * Checks if asset with ticker exists.
     */
    boolean existsByTicker(String ticker);

    /**
     * Finds assets by type (e.g., all STOCK assets).
     */
    @Query("SELECT a FROM Asset a WHERE a.assetType = :assetType")
    java.util.List<Asset> findByAssetType(@Param("assetType") Asset.AssetType assetType);

    /**
     * Finds assets by exchange (e.g., all NASDAQ assets).
     */
    @Query("SELECT a FROM Asset a WHERE a.exchange = :exchange")
    java.util.List<Asset> findByExchange(@Param("exchange") String exchange);

    /**
     * Finds assets by currency.
     */
    @Query("SELECT a FROM Asset a WHERE a.currency = :currency")
    java.util.List<Asset> findByCurrency(@Param("currency") String currency);
}
