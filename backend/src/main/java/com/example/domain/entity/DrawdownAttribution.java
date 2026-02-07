package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DrawdownAttribution - breakdown of drawdown by source.
 */
@Entity
@Table(name = "drawdown_attribution")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrawdownAttribution {

    public enum SourceType {
        POSITION,
        FACTOR,
        DECISION
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private SourceType sourceType;

    @Column(name = "source_key", length = 100)
    private String sourceKey;

    @Column(name = "contribution_percent", precision = 10, scale = 2)
    private BigDecimal contributionPercent;

    @Lob
    @Column(name = "details_json")
    private String detailsJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
