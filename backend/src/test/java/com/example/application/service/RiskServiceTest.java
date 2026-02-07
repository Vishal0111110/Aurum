package com.example.application.service;

import com.example.api.dto.RiskLimitDTO;
import com.example.api.dto.RiskSummaryDTO;
import com.example.domain.entity.RiskLimit;
import com.example.domain.entity.RiskSnapshot;
import com.example.domain.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RiskService Tests")
class RiskServiceTest {

    @InjectMocks
    private RiskService riskService;

    @Mock
    private RiskLimitRepository riskLimitRepository;
    @Mock
    private StressScenarioRepository stressScenarioRepository;
    @Mock
    private RiskSnapshotRepository riskSnapshotRepository;
    @Mock
    private ExposureCreepEventRepository exposureCreepEventRepository;
    @Mock
    private DrawdownAttributionRepository drawdownAttributionRepository;
    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private PositionRepository positionRepository;

    @Test
    @DisplayName("Should return latest risk summary when available")
    void testGetSummary_UsesLatestSnapshot() {
        RiskSnapshot snapshot = RiskSnapshot.builder()
            .riskScore(new BigDecimal("45.5"))
            .correlation(new BigDecimal("0.52"))
            .valueAtRisk(new BigDecimal("15000"))
            .riskTreeJson("{}")
            .build();

        when(riskSnapshotRepository.findTopByOrderByCreatedAtDesc()).thenReturn(Optional.of(snapshot));

        RiskSummaryDTO summary = riskService.getSummary();

        assertEquals(new BigDecimal("45.5"), summary.getRiskScore());
        assertEquals(new BigDecimal("0.52"), summary.getCorrelation());
        verify(riskSnapshotRepository, times(1)).findTopByOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("Should update risk limits")
    void testUpdateRiskLimits() {
        RiskLimit limit = RiskLimit.builder().build();
        when(riskLimitRepository.findAll()).thenReturn(java.util.List.of(limit));
        when(riskLimitRepository.save(any(RiskLimit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RiskLimitDTO request = RiskLimitDTO.builder()
            .maxPositionSizePercent(new BigDecimal("10"))
            .warnDrawdownPercent(new BigDecimal("8"))
            .build();

        RiskLimitDTO response = riskService.updateRiskLimits(request);

        assertEquals(new BigDecimal("10"), response.getMaxPositionSizePercent());
        assertEquals(new BigDecimal("8"), response.getWarnDrawdownPercent());
        verify(riskLimitRepository, times(1)).save(any(RiskLimit.class));
    }
}
