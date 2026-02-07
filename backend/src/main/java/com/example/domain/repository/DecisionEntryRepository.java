package com.example.domain.repository;

import com.example.domain.entity.DecisionEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DecisionEntryRepository extends JpaRepository<DecisionEntry, Long> {
    List<DecisionEntry> findAllByOrderByTimestampDesc();
}
