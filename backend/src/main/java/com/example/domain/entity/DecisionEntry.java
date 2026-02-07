package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DecisionEntry - immutable decision contract and execution details.
 */
@Entity
@Table(name = "decision_entry")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DecisionEntry {

    public enum ActionType {
        BUY,
        SELL,
        ADJUST,
        RESEARCH_PROMOTION,
        MANUAL
    }

    public enum Outcome {
        SUCCESS,
        FAILURE,
        PENDING
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", length = 30)
    private ActionType actionType;

    @Lob
    @Column(name = "intent")
    private String intent;

    @Lob
    @Column(name = "constraints_json")
    private String constraintsJson;

    @Column(name = "expected_horizon_days")
    private Integer expectedHorizonDays;

    @Column(name = "confidence")
    private Integer confidence;

    @Lob
    @Column(name = "failure_definition")
    private String failureDefinition;

    @Column(name = "entry_price", precision = 18, scale = 4)
    private BigDecimal entryPrice;

    @Column(name = "size", precision = 18, scale = 4)
    private BigDecimal size;

    @Column(name = "capital_allocated", precision = 18, scale = 2)
    private BigDecimal capitalAllocated;

    @Column(name = "risk_score", precision = 10, scale = 2)
    private BigDecimal riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 20)
    private Outcome outcome;

    @Column(name = "locked")
    private boolean locked;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
