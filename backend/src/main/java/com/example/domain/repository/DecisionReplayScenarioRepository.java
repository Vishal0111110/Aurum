package com.example.domain.repository;

import com.example.domain.entity.DecisionReplayScenario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DecisionReplayScenarioRepository extends JpaRepository<DecisionReplayScenario, Long> {
    List<DecisionReplayScenario> findByDecisionEntryIdOrderByCreatedAtDesc(Long decisionEntryId);
}
