package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AgentReliability - reliability metrics per agent.
 */
@Entity
@Table(name = "agent_reliability")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AgentReliability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false, length = 30)
    private AgentAssessment.AgentType agentType;

    @Column(name = "accuracy_percent", precision = 10, scale = 2)
    private BigDecimal accuracyPercent;

    @Column(name = "disagreements")
    private Integer disagreements;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
