package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Position Entity - Portfolio Holding of an Asset.
 * Represents a single asset position within a portfolio.
 * 
 * Invariants:
 * - Quantity >= 0
 * - One position per asset per portfolio
 * - Average cost >= 0
 * 
 * Design Patterns:
 * - Aggregate Entity: Part of Portfolio aggregate root
 * - Immutability: Updated only through service layer
 * 
 * SOLID: Single Responsibility - tracks holdings and cost basis
 */
@Entity
@Table(name = "position", indexes = {
    @Index(name = "idx_position_portfolio_asset", columnList = "portfolio_id, asset_id", unique = true),
    @Index(name = "idx_position_portfolio", columnList = "portfolio_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Position {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull(message = "Portfolio cannot be null")
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_position_portfolio"))
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Portfolio portfolio;

    @NotNull(message = "Asset cannot be null")
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false, foreignKey = @ForeignKey(name = "fk_position_asset"))
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Asset asset;

    @NotNull(message = "Quantity cannot be null")
    @DecimalMin(value = "0", inclusive = true, message = "Quantity must be non-negative")
    @Column(name = "quantity", nullable = false, columnDefinition = "DECIMAL(20, 8)")
    private BigDecimal quantity;

    @NotNull(message = "Average cost cannot be null")
    @DecimalMin(value = "0", inclusive = true, message = "Average cost must be non-negative")
    @Column(name = "avg_cost", nullable = false, columnDefinition = "DECIMAL(20, 8)")
    private BigDecimal avgCost;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Calculates the total market value of this position.
     * Market Value = Quantity × Current Price
     * If current price is unavailable, returns 0.
     */
    public BigDecimal calculateMarketValue() {
        return asset.getCurrentPrice()
            .map(price -> quantity.multiply(price))
            .orElse(BigDecimal.ZERO);
    }

    /**
     * Calculates the total cost basis of this position.
     * Total Cost = Quantity × Average Cost
     */
    public BigDecimal calculateTotalCost() {
        return quantity.multiply(avgCost);
    }

    /**
     * Calculates unrealized P&L for this position.
     * Unrealized P&L = Market Value - Cost Basis
     */
    public BigDecimal calculateUnrealizedPnL() {
        return calculateMarketValue().subtract(calculateTotalCost());
    }

    /**
     * Calculates return percentage for this position.
     * Return % = (Unrealized P&L / Cost Basis) × 100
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
     * Updates position with new quantity and average cost.
     * Enforces invariant: quantity >= 0 and avgCost >= 0
     * 
     * @param newQuantity new quantity (must be >= 0)
     * @param newAvgCost new average cost (must be >= 0)
     * @throws IllegalArgumentException if constraints violated
     */
    public void updatePosition(BigDecimal newQuantity, BigDecimal newAvgCost) {
        if (newQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (newAvgCost.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Average cost cannot be negative");
        }
        this.quantity = newQuantity;
        this.avgCost = newAvgCost;
    }

    /**
     * Checks if position has any holdings.
     */
    public boolean hasHoldings() {
        return quantity.compareTo(BigDecimal.ZERO) > 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(portfolio.getId(), asset.getId());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Position other = (Position) obj;
        return Objects.equals(portfolio.getId(), other.portfolio.getId())
            && Objects.equals(asset.getId(), other.asset.getId());
    }
}
