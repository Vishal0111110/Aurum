package com.example.domain.repository;

import com.example.domain.entity.MarketReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MarketReportRepository extends JpaRepository<MarketReport, Long> {
    
    List<MarketReport> findBySymbolOrderByGeneratedAtDesc(String symbol);
    
    List<MarketReport> findByReportTypeOrderByGeneratedAtDesc(String reportType);
    
    List<MarketReport> findTop10ByOrderByGeneratedAtDesc();
}
