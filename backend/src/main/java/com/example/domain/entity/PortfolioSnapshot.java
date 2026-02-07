package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PortfolioSnapshot - Captures portfolio state at a specific point in time
 * Used for historical performance tracking and timeline visualization
 * 
 * This entity records portfolio metrics periodically to enable:
 * - Real-time PnL tracking
 * - Historical performance charts
 * - Time-series analysis
 */
@Entity
@Table(name = "portfolio_snapshot", indexes = {
    @Index(name = "idx_portfolio_snapshot_timestamp", columnList = "timestamp DESC"),
    @Index(name = "idx_portfolio_snapshot_portfolio_time", columnList = "portfolio_id, timestamp DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PortfolioSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private Portfolio portfolio;

    @Column(name = "timestamp", nullable = false)
    @CreationTimestamp
    private LocalDateTime timestamp;

    @Column(name = "total_market_value", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalMarketValue;

    @Column(name = "total_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCost;

    @Column(name = "unrealized_pnl", nullable = false, precision = 19, scale = 4)
    private BigDecimal unrealizedPnL;

    @Column(name = "return_percentage", nullable = false, precision = 19, scale = 4)
    private BigDecimal returnPercentage;

    @Column(name = "active_positions", nullable = false)
    private Integer activePositions;

    @Column(name = "snapshot_source", length = 50)
    @Builder.Default
    private String snapshotSource = "AUTO_REFRESH";

    /**
     * Factory method to create snapshot from portfolio
     */
    public static PortfolioSnapshot createFromPortfolio(Portfolio portfolio, int activePositions) {
        return PortfolioSnapshot.builder()
            .portfolio(portfolio)
            .totalMarketValue(portfolio.calculateTotalMarketValue())
            .totalCost(portfolio.calculateTotalCost())
            .unrealizedPnL(portfolio.calculateUnrealizedPnL())
            .returnPercentage(portfolio.calculateReturnPercentage())
            .activePositions(activePositions)
            .snapshotSource("AUTO_REFRESH")
            .build();
    }
}
