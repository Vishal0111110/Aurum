package com.example.domain.repository;

import com.example.domain.entity.AgentAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentAssessmentRepository extends JpaRepository<AgentAssessment, Long> {
    Optional<AgentAssessment> findTopByAgentTypeOrderByCreatedAtDesc(AgentAssessment.AgentType agentType);
}
