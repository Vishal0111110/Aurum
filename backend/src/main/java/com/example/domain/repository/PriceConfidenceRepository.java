package com.example.domain.repository;

import com.example.domain.entity.PriceConfidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PriceConfidenceRepository extends JpaRepository<PriceConfidence, Long> {
    Optional<PriceConfidence> findTopBySymbolOrderByCapturedAtDesc(String symbol);
}
