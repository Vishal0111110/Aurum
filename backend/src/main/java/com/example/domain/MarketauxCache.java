package com.example.domain;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "marketaux_cache")
public class MarketauxCache {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "last_fetch_time")
    private LocalDateTime lastFetchTime;

    @Column(name = "symbols_list", length = 1000)
    private String symbolsList;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Getters and setters
    // ...
}
