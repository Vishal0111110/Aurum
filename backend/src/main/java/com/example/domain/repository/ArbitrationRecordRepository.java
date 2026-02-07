package com.example.domain.repository;

import com.example.domain.entity.ArbitrationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ArbitrationRecordRepository extends JpaRepository<ArbitrationRecord, Long> {
    Optional<ArbitrationRecord> findTopByOrderByCreatedAtDesc();
}
