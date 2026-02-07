package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * PriceSnapshot Entity - Market Data Point.
 * Immutable snapshot of asset price at a point in time.
 * Used for historical analysis and market data caching.
 * 
 * Design Patterns:
 * - Time-Series Data: Event-based price history
 * - Value Object: Immutable once recorded
 * - Repository Pattern: Accessed via PriceSnapshotRepository
 * 
 * Invariants:
 * - Once created, never modified
 * - Price >= 0
 * - captured_at represents the exact time price was valid
 * 
 * SOLID: Single Responsibility - only stores price data
 */
@Entity
@Table(name = "price_snapshot", indexes = {
    @Index(name = "idx_price_asset_captured", columnList = "asset_id, captured_at", unique = false),
    @Index(name = "idx_price_captured_at", columnList = "captured_at"),
    @Index(name = "idx_price_source", columnList = "source")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotNull(message = "Asset cannot be null")
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false, foreignKey = @ForeignKey(name = "fk_price_snapshot_asset"))
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Asset asset;

    @NotNull(message = "Price cannot be null")
    @DecimalMin(value = "0", inclusive = true, message = "Price must be non-negative")
    @Column(name = "price", nullable = false, columnDefinition = "DECIMAL(20, 8)")
    private BigDecimal price;

    @NotBlank(message = "Source cannot be blank")
    @Size(max = 50, message = "Source must not exceed 50 characters")
    @Column(name = "source", nullable = false, length = 50)
    private String source;

    @CreationTimestamp
    @Column(name = "captured_at", nullable = false, updatable = false)
    private LocalDateTime capturedAt;

    /**
     * Validates that price snapshot cannot be modified.
     * Price snapshots are immutable time-series data.
     * 
     * @throws UnsupportedOperationException always
     */
    @PreUpdate
    private void preventUpdate() {
        throw new UnsupportedOperationException("Price snapshots are immutable and cannot be modified");
    }

    /**
     * Validates that price snapshot cannot be deleted.
     * 
     * @throws UnsupportedOperationException always
     */
    @PreRemove
    private void preventDelete() {
        throw new UnsupportedOperationException("Price snapshots are immutable and cannot be deleted");
    }

    /**
     * Checks if price snapshot is from Yahoo Finance.
     */
    public boolean isFromYahoo() {
        return "YAHOO".equalsIgnoreCase(source);
    }

    /**
     * Checks if price snapshot is from cache.
     */
    public boolean isFromCache() {
        return "CACHE".equalsIgnoreCase(source);
    }

    /**
     * Returns how many seconds old this price snapshot is.
     */
    public long getAgeInSeconds() {
        return java.time.temporal.ChronoUnit.SECONDS
            .between(capturedAt, LocalDateTime.now());
    }

    /**
     * Checks if this price snapshot is stale (older than threshold).
     * 
     * @param thresholdSeconds maximum acceptable age in seconds
     * @return true if older than threshold
     */
    public boolean isStale(long thresholdSeconds) {
        return getAgeInSeconds() > thresholdSeconds;
    }

    @Override
    public int hashCode() {
        return Objects.hash(asset.getId(), capturedAt);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PriceSnapshot other = (PriceSnapshot) obj;
        return Objects.equals(asset.getId(), other.asset.getId())
            && Objects.equals(capturedAt, other.capturedAt);
    }
}
