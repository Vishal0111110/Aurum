package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "market_report")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", length = 500)
    private String title;

    @Column(name = "report_type", length = 50)
    private String reportType;

    @Lob
    @Column(name = "content")
    private String content;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "analyst", length = 100)
    private String analyst;

    @Column(name = "rating", length = 50)
    private String rating;

    @Column(name = "price_target", length = 50)
    private String priceTarget;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
