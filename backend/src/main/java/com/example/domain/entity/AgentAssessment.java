package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AgentAssessment - latest agent assessment.
 */
@Entity
@Table(name = "agent_assessment")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentAssessment {

    public enum AgentType {
        RISK,
        ALPHA,
        DEVILS_ADVOCATE,
        BEHAVIORAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false, length = 30)
    private AgentType agentType;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "risk_score", precision = 10, scale = 2)
    private BigDecimal riskScore;

    @Lob
    @Column(name = "summary_json")
    private String summaryJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
