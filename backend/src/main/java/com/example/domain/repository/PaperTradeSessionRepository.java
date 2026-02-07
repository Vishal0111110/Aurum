package com.example.domain.repository;

import com.example.domain.entity.PaperTradeSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaperTradeSessionRepository extends JpaRepository<PaperTradeSession, Long> {
    Optional<PaperTradeSession> findTopByHypothesisIdOrderByStartedAtDesc(Long hypothesisId);
}
