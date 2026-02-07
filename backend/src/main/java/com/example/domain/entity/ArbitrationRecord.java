package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ArbitrationRecord - agent arbitration summary.
 */
@Entity
@Table(name = "arbitration_record")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArbitrationRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "consensus_score", precision = 10, scale = 2)
    private BigDecimal consensusScore;

    @Lob
    @Column(name = "summary")
    private String summary;

    @Lob
    @Column(name = "minority_opinion")
    private String minorityOpinion;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
