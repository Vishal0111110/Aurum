package com.example.domain.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

/**
 * MarketHistoryCache - Stores cached historical candle payloads.
 * Used to avoid refetching historical data within cache window.
 */
@Entity
@Table(name = "market_history_cache", indexes = {
    @Index(name = "idx_history_symbol_resolution", columnList = "symbol, resolution"),
    @Index(name = "idx_history_fetched_at", columnList = "fetched_at")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketHistoryCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "symbol", nullable = false, length = 20)
    private String symbol;

    @NotBlank
    @Column(name = "resolution", nullable = false, length = 10)
    private String resolution;

    @NotNull
    @Column(name = "from_timestamp", nullable = false)
    private Long fromTimestamp;

    @NotNull
    @Column(name = "to_timestamp", nullable = false)
    private Long toTimestamp;

    @Lob
    @Column(name = "payload_json", nullable = false)
    private String payloadJson;

    @NotNull
    @Column(name = "fetched_at", nullable = false)
    private LocalDateTime fetchedAt;
}
