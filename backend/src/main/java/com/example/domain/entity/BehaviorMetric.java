package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BehaviorMetric - metrics for decision quality.
 */
@Entity
@Table(name = "behavior_metric")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BehaviorMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "metric_name", length = 100)
    private String metricName;

    @Column(name = "metric_value", precision = 18, scale = 4)
    private BigDecimal metricValue;

    @CreationTimestamp
    @Column(name = "recorded_at", updatable = false)
    private LocalDateTime recordedAt;
}
