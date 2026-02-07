package com.example.domain.repository;

import com.example.domain.entity.PortfolioSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for PortfolioSnapshot entity
 * Provides queries for historical portfolio performance tracking
 */
@Repository
public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, Long> {

    /**
     * Find snapshots for a portfolio within a time range
     */
    @Query("SELECT ps FROM PortfolioSnapshot ps WHERE ps.portfolio.id = :portfolioId " +
           "AND ps.timestamp >= :startTime AND ps.timestamp <= :endTime " +
           "ORDER BY ps.timestamp ASC")
    List<PortfolioSnapshot> findByPortfolioIdAndTimeRange(
        @Param("portfolioId") Long portfolioId,
        @Param("startTime") LocalDateTime startTime,
        @Param("endTime") LocalDateTime endTime
    );

    /**
     * Find the most recent N snapshots for a portfolio
     */
    @Query("SELECT ps FROM PortfolioSnapshot ps WHERE ps.portfolio.id = :portfolioId " +
           "ORDER BY ps.timestamp DESC")
    List<PortfolioSnapshot> findRecentByPortfolioId(@Param("portfolioId") Long portfolioId);

    /**
     * Find the latest snapshot for a portfolio
     */
    @Query("SELECT ps FROM PortfolioSnapshot ps WHERE ps.portfolio.id = :portfolioId " +
           "ORDER BY ps.timestamp DESC LIMIT 1")
    Optional<PortfolioSnapshot> findLatestByPortfolioId(@Param("portfolioId") Long portfolioId);

    /**
     * Find snapshots for a portfolio after a specific time
     */
    @Query("SELECT ps FROM PortfolioSnapshot ps WHERE ps.portfolio.id = :portfolioId " +
           "AND ps.timestamp >= :startTime " +
           "ORDER BY ps.timestamp ASC")
    List<PortfolioSnapshot> findByPortfolioIdAfter(
        @Param("portfolioId") Long portfolioId,
        @Param("startTime") LocalDateTime startTime
    );

    /**
     * Delete old snapshots older than a specific date
     */
    @Query("DELETE FROM PortfolioSnapshot ps WHERE ps.timestamp < :cutoffDate")
    void deleteOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Count snapshots for a portfolio
     */
    @Query("SELECT COUNT(ps) FROM PortfolioSnapshot ps WHERE ps.portfolio.id = :portfolioId")
    long countByPortfolioId(@Param("portfolioId") Long portfolioId);
}
