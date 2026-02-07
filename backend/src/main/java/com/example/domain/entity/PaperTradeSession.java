package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PaperTradeSession - simulated trading session for hypothesis.
 */
@Entity
@Table(name = "paper_trade_session")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaperTradeSession {

    public enum Status {
        RUNNING,
        STOPPED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hypothesis_id", nullable = false)
    private Hypothesis hypothesis;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status;

    @Column(name = "capital_deployed", precision = 18, scale = 2)
    private BigDecimal capitalDeployed;

    @Lob
    @Column(name = "metrics_json")
    private String metricsJson;

    @CreationTimestamp
    @Column(name = "started_at", updatable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;
}
