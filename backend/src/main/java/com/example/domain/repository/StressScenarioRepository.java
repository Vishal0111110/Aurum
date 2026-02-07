package com.example.domain.repository;

import com.example.domain.entity.StressScenario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StressScenarioRepository extends JpaRepository<StressScenario, Long> {
}
