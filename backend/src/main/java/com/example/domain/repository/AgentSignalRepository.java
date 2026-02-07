package com.example.domain.repository;

import com.example.domain.entity.AgentAssessment;
import com.example.domain.entity.AgentSignal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AgentSignalRepository extends JpaRepository<AgentSignal, Long> {
    List<AgentSignal> findByAgentTypeOrderByCreatedAtDesc(AgentAssessment.AgentType agentType);
}
