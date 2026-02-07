package com.example.domain.repository;

import com.example.domain.entity.SlippageReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlippageReportRepository extends JpaRepository<SlippageReport, Long> {
    Optional<SlippageReport> findTopByOrderByCreatedAtDesc();
}
