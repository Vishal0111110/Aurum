package com.example.domain.repository;

import com.example.domain.entity.DrawdownAttribution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DrawdownAttributionRepository extends JpaRepository<DrawdownAttribution, Long> {
}
