package com.example.domain.repository;

import com.example.domain.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * TransactionRepository - Data Access for Immutable Transaction Records
 * 
 * Design Pattern: Event Store (Event Sourcing foundation)
 * - All writes are immutable appends
 * - Provides complete audit trail
 * - Read-optimized for historical analysis
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    /**
     * Retrieves all transactions for a portfolio, ordered by execution time.
     * Used for audit trail and historical analysis.
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId " +
           "ORDER BY t.executedAt DESC")
    List<Transaction> findAllByPortfolioId(@Param("portfolioId") Long portfolioId);

    /**
     * Retrieves all transactions for a portfolio with pagination.
     * Useful for large audit trails.
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId " +
           "ORDER BY t.executedAt DESC")
    Page<Transaction> findAllByPortfolioId(
        @Param("portfolioId") Long portfolioId,
        Pageable pageable);

    /**
     * Retrieves transactions for a specific asset within a portfolio.
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId AND t.asset.id = :assetId " +
           "ORDER BY t.executedAt DESC")
    List<Transaction> findByPortfolioIdAndAssetId(
        @Param("portfolioId") Long portfolioId,
        @Param("assetId") Long assetId);

    /**
     * Retrieves transactions for a specific ticker within a portfolio.
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId AND t.asset.ticker = :ticker " +
           "ORDER BY t.executedAt DESC")
    List<Transaction> findByPortfolioIdAndAssetTicker(
        @Param("portfolioId") Long portfolioId,
        @Param("ticker") String ticker);

    /**
     * Retrieves transactions by type (BUY, SELL, ADJUST).
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId AND t.type = :type " +
           "ORDER BY t.executedAt DESC")
    List<Transaction> findByPortfolioIdAndType(
        @Param("portfolioId") Long portfolioId,
        @Param("type") Transaction.TransactionType type);

    /**
     * Retrieves transactions within a date range.
     * Useful for performance analysis and reporting.
     */
    @Query("SELECT t FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId " +
           "AND t.executedAt >= :startDate " +
           "AND t.executedAt <= :endDate " +
           "ORDER BY t.executedAt DESC")
    List<Transaction> findByPortfolioIdAndDateRange(
        @Param("portfolioId") Long portfolioId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate);

    /**
     * Counts buy transactions for a portfolio.
     */
    @Query("SELECT COUNT(t) FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId AND t.type = 'BUY'")
    long countBuyTransactions(@Param("portfolioId") Long portfolioId);

    /**
     * Counts sell transactions for a portfolio.
     */
    @Query("SELECT COUNT(t) FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId AND t.type = 'SELL'")
    long countSellTransactions(@Param("portfolioId") Long portfolioId);

    /**
     * Counts total transactions for a portfolio.
     */
    @Query("SELECT COUNT(t) FROM Transaction t " +
           "WHERE t.portfolio.id = :portfolioId")
    long countByPortfolioId(@Param("portfolioId") Long portfolioId);
}
