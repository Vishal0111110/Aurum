package com.example.domain.repository;

import com.example.domain.entity.PriceSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * PriceSnapshotRepository - Data Access for Historical Price Data
 * 
 * Design Pattern: Time-Series Repository
 * - Manages immutable price history
 * - Optimized for time-range queries
 * - Supports both recent and historical lookups
 */
@Repository
public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, Long> {

    /**
     * Finds the most recent price snapshot for an asset.
     * Used for current market value calculations.
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.id = :assetId " +
           "ORDER BY ps.capturedAt DESC " +
           "LIMIT 1")
    Optional<PriceSnapshot> findLatestByAssetId(@Param("assetId") Long assetId);

    /**
     * Finds the most recent price snapshot for an asset by ticker.
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.ticker = :ticker " +
           "ORDER BY ps.capturedAt DESC " +
           "LIMIT 1")
    Optional<PriceSnapshot> findLatestByTicker(@Param("ticker") String ticker);

    /**
     * Retrieves all price snapshots for an asset, ordered by time (newest first).
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.id = :assetId " +
           "ORDER BY ps.capturedAt DESC")
    List<PriceSnapshot> findAllByAssetId(@Param("assetId") Long assetId);

    /**
     * Retrieves price snapshots for an asset within a date range.
     * Used for historical analysis and charting.
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.id = :assetId " +
           "AND ps.capturedAt >= :startTime " +
           "AND ps.capturedAt <= :endTime " +
           "ORDER BY ps.capturedAt ASC")
    List<PriceSnapshot> findByAssetIdAndDateRange(
        @Param("assetId") Long assetId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * Retrieves price snapshots for a ticker within a date range.
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.ticker = :ticker " +
           "AND ps.capturedAt >= :startTime " +
           "AND ps.capturedAt <= :endTime " +
           "ORDER BY ps.capturedAt ASC")
    List<PriceSnapshot> findByTickerAndDateRange(
        @Param("ticker") String ticker,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * Retrieves price snapshots by source (YAHOO, CACHE, etc).
     * Useful for identifying data quality issues.
     */
    @Query("SELECT ps FROM PriceSnapshot ps " +
           "WHERE ps.asset.id = :assetId AND ps.source = :source " +
           "ORDER BY ps.capturedAt DESC")
    List<PriceSnapshot> findByAssetIdAndSource(
        @Param("assetId") Long assetId,
        @Param("source") String source);

    /**
     * Checks if price data exists for an asset within a date range.
     */
    @Query("SELECT COUNT(ps) > 0 FROM PriceSnapshot ps " +
           "WHERE ps.asset.id = :assetId " +
           "AND ps.capturedAt >= :startTime " +
           "AND ps.capturedAt <= :endTime")
    boolean existsByAssetIdAndDateRange(
        @Param("assetId") Long assetId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime);

    /**
     * Deletes old price snapshots older than specified date.
     * Used for data cleanup and optimization.
     */
    @Query("DELETE FROM PriceSnapshot ps WHERE ps.capturedAt < :beforeDate")
    void deleteOlderThan(@Param("beforeDate") LocalDateTime beforeDate);

    /**
     * Counts total price snapshots for an asset.
     */
    long countByAssetId(Long assetId);
}
