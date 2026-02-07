package com.example.domain.repository;

import com.example.domain.entity.BehaviorMetric;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BehaviorMetricRepository extends JpaRepository<BehaviorMetric, Long> {
}
