package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * MarketAuxCache - Tracks the last fetch time of MarketAux news to implement 2-hour caching
 */
@Entity
@Table(name = "marketaux_cache")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketAuxCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "symbols_list", length = 1000)
    private String symbolsList; // comma-separated list of symbols

    @Column(name = "last_fetch_time")
    private LocalDateTime lastFetchTime;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Check if cache is still valid (less than 2 hours old)
     */
    public boolean isValid() {
        if (lastFetchTime == null) {
            return false;
        }
        return LocalDateTime.now().minusHours(2).isBefore(lastFetchTime);
    }
}
