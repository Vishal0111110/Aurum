package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * PromotionChecklist - tracks promotion readiness to live.
 */
@Entity
@Table(name = "promotion_checklist")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromotionChecklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hypothesis_id", nullable = false, unique = true)
    private Hypothesis hypothesis;

    @Column(name = "min_backtest_met")
    private boolean minBacktestMet;

    @Column(name = "sharpe_met")
    private boolean sharpeMet;

    @Column(name = "capital_relevance_met")
    private boolean capitalRelevanceMet;

    @Column(name = "paper_trading_days")
    private Integer paperTradingDays;

    @Column(name = "required_paper_trading_days")
    private Integer requiredPaperTradingDays;

    @Column(name = "ready_for_promotion")
    private boolean readyForPromotion;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
