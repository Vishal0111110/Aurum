package com.example.domain.repository;

import com.example.domain.entity.Portfolio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * PortfolioRepository - Data Access for Portfolio Aggregate Root
 * 
 * Design Pattern: Repository Pattern
 * - Abstracts data persistence layer
 * - Provides domain-focused query methods
 * - Implements CQRS for read optimization
 */
@Repository
public interface PortfolioRepository extends JpaRepository<Portfolio, Long> {

    /**
     * Finds portfolio by name.
     * Single-user system constraint: at most one portfolio.
     */
    Optional<Portfolio> findByName(String name);

    /**
     * Retrieves the primary portfolio (first and only one in single-user system).
     * Optimized query with eager loading of positions.
     */
    @Query("SELECT p FROM Portfolio p " +
           "LEFT JOIN FETCH p.positions " +
           "ORDER BY p.id LIMIT 1")
    Optional<Portfolio> findPrimaryPortfolio();

    /**
     * Checks if a portfolio exists with given name.
     */
    boolean existsByName(String name);

    /**
     * Counts total portfolios in system.
     * In single-user system, should always return 0 or 1.
     */
    long count();
}
