package com.example.domain;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "market_history_cache")
public class MarketHistoryCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fetched_at")
    private LocalDateTime fetchedAt;

    @Column(name = "from_timestamp")
    private Long fromTimestamp;

    @Column(name = "payload_json", columnDefinition = "TEXT")
    private String payloadJson;

    @Column(name = "resolution", length = 10)
    private String resolution;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Column(name = "to_timestamp")
    private Long toTimestamp;

    // Getters and setters
    // ...
}
