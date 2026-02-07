package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * StressScenario - configuration for stress tests.
 */
@Entity
@Table(name = "stress_scenario")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StressScenario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "volatility_multiplier", precision = 10, scale = 2)
    private BigDecimal volatilityMultiplier;

    @Column(name = "correlation_shift", precision = 10, scale = 2)
    private BigDecimal correlationShift;

    @Column(name = "liquidity_reduction_percent", precision = 10, scale = 2)
    private BigDecimal liquidityReductionPercent;

    @Lob
    @Column(name = "custom_factors_json")
    private String customFactorsJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
