package com.example.domain.repository;

import com.example.domain.entity.DecisionNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DecisionNoteRepository extends JpaRepository<DecisionNote, Long> {
    List<DecisionNote> findByDecisionEntryIdOrderByCreatedAtDesc(Long decisionEntryId);
}
