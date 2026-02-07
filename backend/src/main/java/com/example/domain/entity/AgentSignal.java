package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AgentSignal - individual agent recommendation.
 */
@Entity
@Table(name = "agent_signal")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentSignal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false, length = 30)
    private AgentAssessment.AgentType agentType;

    @Column(name = "action", length = 20)
    private String action;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Column(name = "confidence", precision = 10, scale = 2)
    private BigDecimal confidence;

    @Column(name = "horizon_days")
    private Integer horizonDays;

    @Lob
    @Column(name = "rationale")
    private String rationale;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
