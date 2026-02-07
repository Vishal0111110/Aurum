package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Hypothesis - Research hypothesis definition.
 */
@Entity
@Table(name = "hypothesis")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hypothesis {

    public enum Status {
        ACTIVE,
        ARCHIVED,
        VALIDATING,
        PAPER_TRADING,
        PASSED,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private Status status;

    @Lob
    @Column(name = "objective")
    private String objective;

    @Lob
    @Column(name = "constraints_json")
    private String constraintsJson;

    @Lob
    @Column(name = "failure_criteria_json")
    private String failureCriteriaJson;

    @Column(name = "time_horizon_unit", length = 20)
    private String timeHorizonUnit;

    @Column(name = "confidence")
    private Integer confidence;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
