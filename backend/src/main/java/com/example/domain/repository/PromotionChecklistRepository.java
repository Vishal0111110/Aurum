package com.example.domain.repository;

import com.example.domain.entity.PromotionChecklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PromotionChecklistRepository extends JpaRepository<PromotionChecklist, Long> {
    Optional<PromotionChecklist> findByHypothesisId(Long hypothesisId);
}
