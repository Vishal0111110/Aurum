package com.example.domain.repository;

import com.example.domain.entity.RiskSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiskSnapshotRepository extends JpaRepository<RiskSnapshot, Long> {
    Optional<RiskSnapshot> findTopByOrderByCreatedAtDesc();
}
