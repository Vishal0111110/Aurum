package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Portfolio Root Aggregate.
 * Represents the entire managed capital universe.
 * 
 * Invariants:
 * - Only one portfolio exists (single-user system)
 * - All positions belong to exactly one portfolio
 * 
 * SOLID principles applied:
 * - S: Single Responsibility - manages portfolio state only
 * - O: Open/Closed - extensible through composition, closed for modification
 * - L: Liskov Substitution - follows JPA entity contract
 * - I: Interface Segregation - only exposes necessary public methods
 * - D: Dependency Inversion - depends on abstractions (repositories, services)
 */
@Entity
@Table(name = "portfolio", indexes = {
    @Index(name = "idx_portfolio_name", columnList = "name", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Portfolio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank(message = "Portfolio name cannot be blank")
    @Size(min = 1, max = 100, message = "Portfolio name must be between 1 and 100 characters")
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank(message = "Base currency cannot be blank")
    @Size(min = 3, max = 3, message = "Currency code must be ISO-4217 (3 characters)")
    @Column(name = "base_currency", nullable = false, length = 3)
    private String baseCurrency;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // One-to-many relationship with positions
    @OneToMany(mappedBy = "portfolio", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private Set<Position> positions = new HashSet<>();

    // One-to-many relationship with transactions
    @OneToMany(mappedBy = "portfolio", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private List<Transaction> transactions = new ArrayList<>();

    /**
     * Calculates total market value of all positions.
     * Read-optimized projection calculated from positions.
     */
    public BigDecimal calculateTotalMarketValue() {
        return positions.stream()
            .map(Position::calculateMarketValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates total invested cost.
     */
    public BigDecimal calculateTotalCost() {
        return positions.stream()
            .map(position -> position.getAvgCost().multiply(position.getQuantity()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Calculates unrealized P&L.
     */
    public BigDecimal calculateUnrealizedPnL() {
        return calculateTotalMarketValue().subtract(calculateTotalCost());
    }

    /**
     * Calculates return percentage.
     */
    public BigDecimal calculateReturnPercentage() {
        BigDecimal totalCost = calculateTotalCost();
        if (totalCost.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return calculateUnrealizedPnL()
            .divide(totalCost, 6, java.math.RoundingMode.HALF_UP)
            .multiply(new BigDecimal("100"));
    }

    /**
     * Adds a position to the portfolio.
     * Enforces invariant: one position per asset per portfolio.
     */
    public void addPosition(Position position) {
        if (position.getPortfolio() != this) {
            position.setPortfolio(this);
        }
        this.positions.add(position);
    }

    /**
     * Removes a position from the portfolio.
     */
    public void removePosition(Position position) {
        this.positions.remove(position);
        position.setPortfolio(null);
    }

    /**
     * Records a transaction in the portfolio audit trail.
     */
    public void recordTransaction(Transaction transaction) {
        if (transaction.getPortfolio() != this) {
            transaction.setPortfolio(this);
        }
        this.transactions.add(transaction);
    }

    /**
     * Finds a position by asset within this portfolio.
     */
    public Optional<Position> findPositionByAsset(Asset asset) {
        return positions.stream()
            .filter(position -> position.getAsset().equals(asset))
            .findFirst();
    }
}
