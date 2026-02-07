package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PriceConfidence - confidence band for a symbol.
 */
@Entity
@Table(name = "price_confidence")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceConfidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Column(name = "current_price", precision = 18, scale = 4)
    private BigDecimal currentPrice;

    @Column(name = "lower_band", precision = 18, scale = 4)
    private BigDecimal lowerBand;

    @Column(name = "upper_band", precision = 18, scale = 4)
    private BigDecimal upperBand;

    @Column(name = "staleness_seconds")
    private Integer stalenessSeconds;

    @CreationTimestamp
    @Column(name = "captured_at", updatable = false)
    private LocalDateTime capturedAt;
}
