package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Asset Entity - Financial Instrument Metadata.
 * Represents stocks, bonds, ETFs, cash, or other tradable instruments.
 * 
 * Design Patterns:
 * - Value Object: Immutable metadata (ticker, exchange, currency)
 * - Repository Pattern: Accessed via AssetRepository
 * 
 * SOLID: Single Responsibility - only manages asset attributes
 */
@Entity
@Table(name = "asset", indexes = {
    @Index(name = "idx_asset_ticker", columnList = "ticker", unique = true),
    @Index(name = "idx_asset_type", columnList = "asset_type")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @NotBlank(message = "Ticker cannot be blank")
    @Size(min = 1, max = 20, message = "Ticker must be between 1 and 20 characters")
    @Column(name = "ticker", nullable = false, unique = true, length = 20)
    private String ticker;

    @NotNull(message = "Asset type cannot be null")
    @Enumerated(EnumType.STRING)
    @Column(name = "asset_type", nullable = false, length = 20)
    private AssetType assetType;

    @Size(max = 20, message = "Exchange code must not exceed 20 characters")
    @Column(name = "exchange", nullable = true, length = 20)
    private String exchange;

    @NotBlank(message = "Currency cannot be blank")
    @Size(min = 3, max = 3, message = "Currency code must be ISO-4217 (3 characters)")
    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // One-to-many relationship with positions
    @OneToMany(mappedBy = "asset", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private Set<Position> positions = new HashSet<>();

    // One-to-many relationship with transactions
    @OneToMany(mappedBy = "asset", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private List<Transaction> transactions = new ArrayList<>();

    // One-to-many relationship with price snapshots
    @OneToMany(mappedBy = "asset", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private List<PriceSnapshot> priceSnapshots = new ArrayList<>();

    /**
     * Asset type enumeration (STOCK, BOND, ETF, CASH)
     */
    public enum AssetType {
        STOCK,
        BOND,
        ETF,
        CASH
    }

    /**
     * Adds a price snapshot for this asset.
     */
    public void recordPriceSnapshot(PriceSnapshot snapshot) {
        if (snapshot.getAsset() != this) {
            snapshot.setAsset(this);
        }
        this.priceSnapshots.add(snapshot);
    }

    /**
     * Retrieves the latest price snapshot.
     */
    public Optional<PriceSnapshot> getLatestPrice() {
        return priceSnapshots.stream()
            .max(Comparator.comparing(PriceSnapshot::getCapturedAt));
    }

    /**
     * Retrieves current price as BigDecimal, or Optional.empty() if no price available.
     */
    public Optional<BigDecimal> getCurrentPrice() {
        return getLatestPrice().map(PriceSnapshot::getPrice);
    }

    /**
     * Validates asset is of specific type.
     */
    public boolean isType(AssetType type) {
        return this.assetType == type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticker);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Asset other = (Asset) obj;
        return Objects.equals(ticker, other.ticker);
    }
}
