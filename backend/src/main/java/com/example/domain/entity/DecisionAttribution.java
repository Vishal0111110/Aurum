package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DecisionAttribution - performance attribution for decision.
 */
@Entity
@Table(name = "decision_attribution")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecisionAttribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_entry_id", nullable = false, unique = true)
    private DecisionEntry decisionEntry;

    @Column(name = "current_pnl", precision = 18, scale = 2)
    private BigDecimal currentPnl;

    @Column(name = "return_percent", precision = 10, scale = 2)
    private BigDecimal returnPercent;

    @Column(name = "days_held")
    private Integer daysHeld;

    @Column(name = "drawdown_percent", precision = 10, scale = 2)
    private BigDecimal drawdownPercent;

    @Lob
    @Column(name = "factor_attribution_json")
    private String factorAttributionJson;

    @Column(name = "horizon_status", length = 30)
    private String horizonStatus;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
