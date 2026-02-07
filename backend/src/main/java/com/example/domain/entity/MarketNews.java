package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "market_news")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketNews {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "headline", length = 500)
    private String headline;

    @Lob
    @Column(name = "summary")
    private String summary;

    @Column(name = "source", length = 100)
    private String source;

    @Column(name = "url", length = 500)
    private String url;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Lob
    @Column(name = "symbols_json")
    private String symbolsJson;

    @Column(name = "sentiment", length = 20)
    private String sentiment;

    @Column(name = "relevance_score")
    private Integer relevanceScore;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
