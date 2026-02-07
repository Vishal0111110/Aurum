package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PositionSnapshot - Captures individual position state at a specific point in time
 * Used for tracking performance of specific stocks/positions over time
 * 
 * This entity records position metrics periodically to enable:
 * - Individual stock performance tracking from purchase date
 * - Position-level PnL charts
 * - Historical analysis of specific holdings
 */
@Entity
@Table(name = "position_snapshot", indexes = {
    @Index(name = "idx_position_snapshot_timestamp", columnList = "timestamp DESC"),
    @Index(name = "idx_position_snapshot_position_time", columnList = "position_id, timestamp DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PositionSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "position_id", nullable = false)
    private Position position;

    @Column(name = "timestamp", nullable = false)
    @CreationTimestamp
    private LocalDateTime timestamp;

    @Column(name = "quantity", nullable = false, precision = 20, scale = 8)
    private BigDecimal quantity;

    @Column(name = "current_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal currentPrice;

    @Column(name = "market_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal marketValue;

    @Column(name = "cost_basis", nullable = false, precision = 19, scale = 4)
    private BigDecimal costBasis;

    @Column(name = "unrealized_pnl", nullable = false, precision = 19, scale = 4)
    private BigDecimal unrealizedPnL;

    @Column(name = "return_percentage", nullable = false, precision = 19, scale = 4)
    private BigDecimal returnPercentage;

    @Column(name = "snapshot_source", length = 50)
    @Builder.Default
    private String snapshotSource = "AUTO_REFRESH";

    /**
     * Factory method to create snapshot from position and current price
     */
    public static PositionSnapshot createFromPosition(Position position, BigDecimal currentPrice) {
        BigDecimal marketValue = position.getQuantity().multiply(currentPrice);
        BigDecimal costBasis = position.calculateTotalCost();
        BigDecimal unrealizedPnL = marketValue.subtract(costBasis);
        BigDecimal returnPercentage = costBasis.compareTo(BigDecimal.ZERO) > 0
            ? unrealizedPnL.divide(costBasis, 6, java.math.RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;
        
        return PositionSnapshot.builder()
            .position(position)
            .quantity(position.getQuantity())
            .currentPrice(currentPrice)
            .marketValue(marketValue)
            .costBasis(costBasis)
            .unrealizedPnL(unrealizedPnL)
            .returnPercentage(returnPercentage)
            .snapshotSource("AUTO_REFRESH")
            .build();
    }
}
