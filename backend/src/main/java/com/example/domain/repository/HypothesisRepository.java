package com.example.domain.repository;

import com.example.domain.entity.Hypothesis;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HypothesisRepository extends JpaRepository<Hypothesis, Long> {
}
