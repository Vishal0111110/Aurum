package com.example.domain.repository;

import com.example.domain.entity.MarketNews;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MarketNewsRepository extends JpaRepository<MarketNews, Long> {
    
    List<MarketNews> findByPublishedAtAfterOrderByPublishedAtDesc(LocalDateTime after);
    
    @Query("SELECT n FROM MarketNews n WHERE n.symbolsJson LIKE %:symbol% ORDER BY n.publishedAt DESC")
    List<MarketNews> findBySymbol(@Param("symbol") String symbol);
    
    List<MarketNews> findTop20ByOrderByPublishedAtDesc();
}
