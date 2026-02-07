package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ExposureCreepEvent - detected size creep without explicit decisions.
 */
@Entity
@Table(name = "exposure_creep_event")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExposureCreepEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "symbol", nullable = false, length = 20)
    private String symbol;

    @Column(name = "start_size", precision = 18, scale = 4)
    private BigDecimal startSize;

    @Column(name = "current_size", precision = 18, scale = 4)
    private BigDecimal currentSize;

    @Column(name = "growth_percent", precision = 10, scale = 2)
    private BigDecimal growthPercent;

    @Column(name = "decision_count")
    private Integer decisionCount;

    @CreationTimestamp
    @Column(name = "detected_at", updatable = false)
    private LocalDateTime detectedAt;
}
