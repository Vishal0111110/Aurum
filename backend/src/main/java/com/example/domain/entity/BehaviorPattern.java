package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BehaviorPattern - detected behavioral pattern or bias.
 */
@Entity
@Table(name = "behavior_pattern")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BehaviorPattern {

    public enum ValidationStatus {
        HYPOTHESIS,
        CONFIRMED,
        DISPUTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "confidence", precision = 10, scale = 2)
    private BigDecimal confidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "validation_status", length = 20)
    private ValidationStatus validationStatus;

    @CreationTimestamp
    @Column(name = "first_detected_at", updatable = false)
    private LocalDateTime firstDetectedAt;
}
