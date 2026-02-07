package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Transaction Entity - Immutable Audit-Grade Record.
 * Represents an immutable capital movement record.
 * Every buy, sell, or adjustment is recorded for audit trail.
 * 
 * Design Patterns:
 * - Event Sourcing Foundation: Each transaction is an immutable event
 * - Audit Trail: Complete history for compliance
 * - Value Object: Immutable once created
 * 
 * Invariants:
 * - Once created, cannot be modified
 * - Quantity is signed (positive for BUY, negative for SELL)
 * - executed_at <= recorded_at (execution happens before recording)
 * 
 * SOLID: Single Responsibility - only tracks transaction immutable facts
 */
@Entity
@Table(name = "transaction", indexes = {
    @Index(name = "idx_transaction_portfolio", columnList = "portfolio_id"),
    @Index(name = "idx_transaction_asset", columnList = "asset_id"),
    @Index(name = "idx_transaction_executed_at", columnList = "executed_at"),
    @Index(name = "idx_transaction_type", columnList = "txn_type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull(message = "Portfolio cannot be null")
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaction_portfolio"))
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Portfolio portfolio;

    @NotNull(message = "Asset cannot be null")
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false, foreignKey = @ForeignKey(name = "fk_transaction_asset"))
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Asset asset;

    @NotNull(message = "Transaction type cannot be null")
    @Enumerated(EnumType.STRING)
    @Column(name = "txn_type", nullable = false, length = 20)
    private TransactionType type;

    @NotNull(message = "Quantity cannot be null")
    @Column(name = "quantity", nullable = false, columnDefinition = "DECIMAL(20, 8)")
    private BigDecimal quantity;

    @NotNull(message = "Price cannot be null")
    @DecimalMin(value = "0", inclusive = true, message = "Price must be non-negative")
    @Column(name = "price", nullable = false, columnDefinition = "DECIMAL(20, 8)")
    private BigDecimal price;

    @CreationTimestamp
    @Column(name = "executed_at", nullable = false, updatable = false)
    private LocalDateTime executedAt;

    @CreationTimestamp
    @Column(name = "recorded_at", nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    /**
     * Transaction type enumeration
     * - BUY: Purchase of asset (quantity positive)
     * - SELL: Sale of asset (quantity negative)
     * - ADJUST: Manual adjustment (quantity signed)
     */
    public enum TransactionType {
        BUY,
        SELL,
        ADJUST
    }

    /**
     * Calculates the total notional amount of this transaction.
     * Notional = Quantity × Price
     */
    public BigDecimal calculateNotional() {
        return quantity.abs().multiply(price);
    }

    /**
     * Validates the transaction is immutable.
     * This is called in the repository before any update attempt.
     * 
     * @throws UnsupportedOperationException always, as transactions are immutable
     */
    @PreUpdate
    private void preventUpdate() {
        throw new UnsupportedOperationException("Transactions are immutable and cannot be modified");
    }

    /**
     * Validates the transaction is immutable.
     * This is called in the repository before any delete attempt.
     * 
     * @throws UnsupportedOperationException always, as transactions are immutable
     */
    @PreRemove
    private void preventDelete() {
        throw new UnsupportedOperationException("Transactions are immutable and cannot be deleted");
    }

    /**
     * Checks if this is a buy transaction.
     */
    public boolean isBuy() {
        return type == TransactionType.BUY;
    }

    /**
     * Checks if this is a sell transaction.
     */
    public boolean isSell() {
        return type == TransactionType.SELL;
    }

    /**
     * Checks if this is an adjustment transaction.
     */
    public boolean isAdjustment() {
        return type == TransactionType.ADJUST;
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return super.equals(obj);
    }
}
