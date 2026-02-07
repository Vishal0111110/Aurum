package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * SlippageReport - aggregate slippage metrics.
 */
@Entity
@Table(name = "slippage_report")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SlippageReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "average_slippage", precision = 18, scale = 4)
    private BigDecimal averageSlippage;

    @Column(name = "average_slippage_percent", precision = 10, scale = 4)
    private BigDecimal averageSlippagePercent;

    @Lob
    @Column(name = "details_json")
    private String detailsJson;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
