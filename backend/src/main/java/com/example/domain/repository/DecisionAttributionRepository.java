package com.example.domain.repository;

import com.example.domain.entity.DecisionAttribution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DecisionAttributionRepository extends JpaRepository<DecisionAttribution, Long> {
    Optional<DecisionAttribution> findByDecisionEntryId(Long decisionEntryId);
}
