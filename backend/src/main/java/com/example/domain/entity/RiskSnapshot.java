package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * RiskSnapshot - stores computed risk summary and tree.
 */
@Entity
@Table(name = "risk_snapshot")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "risk_score", precision = 10, scale = 2)
    private BigDecimal riskScore;

    @Column(name = "correlation", precision = 10, scale = 4)
    private BigDecimal correlation;

    @Column(name = "value_at_risk", precision = 18, scale = 2)
    private BigDecimal valueAtRisk;

    @Lob
    @Column(name = "risk_tree_json")
    private String riskTreeJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
