package com.example.domain.repository;

import com.example.domain.entity.AgentAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AgentAlertRepository extends JpaRepository<AgentAlert, Long> {
    List<AgentAlert> findTop100ByOrderByTimestampDesc();
    void deleteByTimestampBefore(LocalDateTime timestamp);
}
