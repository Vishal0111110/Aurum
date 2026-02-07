package com.example.domain.repository;

import com.example.domain.entity.AgentConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentConfigRepository extends JpaRepository<AgentConfig, Long> {
}
