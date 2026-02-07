package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * RiskLimit - Global risk limits configuration.
 */
@Entity
@Table(name = "risk_limit")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskLimit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "max_position_size_percent", precision = 10, scale = 2)
    private BigDecimal maxPositionSizePercent;

    @Column(name = "max_sector_exposure_percent", precision = 10, scale = 2)
    private BigDecimal maxSectorExposurePercent;

    @Column(name = "max_single_stock_risk_amount", precision = 18, scale = 2)
    private BigDecimal maxSingleStockRiskAmount;

    @Column(name = "max_single_stock_risk_percent", precision = 10, scale = 2)
    private BigDecimal maxSingleStockRiskPercent;

    @Column(name = "daily_loss_limit_amount", precision = 18, scale = 2)
    private BigDecimal dailyLossLimitAmount;

    @Column(name = "daily_loss_limit_percent", precision = 10, scale = 2)
    private BigDecimal dailyLossLimitPercent;

    @Column(name = "require_journal_for_large_positions")
    private boolean requireJournalForLargePositions;

    @Column(name = "require_agent_review")
    private boolean requireAgentReview;

    @Column(name = "block_trades_during_halt")
    private boolean blockTradesDuringHalt;

    @Column(name = "warn_correlation_percent", precision = 10, scale = 2)
    private BigDecimal warnCorrelationPercent;

    @Column(name = "warn_drawdown_percent", precision = 10, scale = 2)
    private BigDecimal warnDrawdownPercent;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
