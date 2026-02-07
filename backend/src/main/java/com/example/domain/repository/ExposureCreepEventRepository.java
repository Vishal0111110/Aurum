package com.example.domain.repository;

import com.example.domain.entity.ExposureCreepEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExposureCreepEventRepository extends JpaRepository<ExposureCreepEvent, Long> {
}
