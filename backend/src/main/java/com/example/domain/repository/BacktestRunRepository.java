package com.example.domain.repository;

import com.example.domain.entity.BacktestRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BacktestRunRepository extends JpaRepository<BacktestRun, Long> {
    List<BacktestRun> findByHypothesisIdOrderByCreatedAtDesc(Long hypothesisId);
}
