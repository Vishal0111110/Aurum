package com.example.domain.repository;

import com.example.domain.entity.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * PositionRepository - Data Access for Position Entities
 * 
 * Design Pattern: Repository Pattern
 * - Manages portfolio position persistence
 * - Enforces unique constraint: one position per asset per portfolio
 * - Provides read-optimized queries
 */
@Repository
public interface PositionRepository extends JpaRepository<Position, Long> {

    /**
     * Finds all positions for a specific portfolio.
     * Optimized with eager loading of asset and price snapshots.
     */
    @Query("SELECT p FROM Position p " +
           "JOIN FETCH p.asset a " +
           "LEFT JOIN FETCH a.priceSnapshots " +
           "WHERE p.portfolio.id = :portfolioId")
    List<Position> findAllByPortfolioId(@Param("portfolioId") Long portfolioId);

    /**
     * Finds a specific position by portfolio and asset.
     * Optimized with eager loading of asset and its price snapshots.
     */
    @Query("SELECT p FROM Position p " +
           "JOIN FETCH p.asset a " +
           "LEFT JOIN FETCH a.priceSnapshots " +
           "WHERE p.portfolio.id = :portfolioId AND a.id = :assetId")
    Optional<Position> findByPortfolioIdAndAssetId(
        @Param("portfolioId") Long portfolioId,
        @Param("assetId") Long assetId);

    /**
     * Finds a position by portfolio and ticker symbol.
     * Convenient method for API operations using ticker instead of ID.
     */
    @Query("SELECT p FROM Position p " +
           "JOIN FETCH p.asset a " +
           "WHERE p.portfolio.id = :portfolioId AND a.ticker = :ticker")
    Optional<Position> findByPortfolioIdAndAssetTicker(
        @Param("portfolioId") Long portfolioId,
        @Param("ticker") String ticker);

    /**
     * Counts positions in a portfolio with holdings.
     * Returns count of positions where quantity > 0.
     */
    @Query("SELECT COUNT(p) FROM Position p " +
           "WHERE p.portfolio.id = :portfolioId AND p.quantity > 0")
    long countActivePositions(@Param("portfolioId") Long portfolioId);

    /**
     * Checks if position exists for portfolio and asset.
     */
    boolean existsByPortfolioIdAndAssetId(Long portfolioId, Long assetId);

    /**
     * Deletes all positions for a portfolio.
     * Used when removing a portfolio completely.
     */
    void deleteAllByPortfolioId(Long portfolioId);
}
