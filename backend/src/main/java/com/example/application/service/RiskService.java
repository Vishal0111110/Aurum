package com.example.application.service;

import com.example.api.dto.*;
import com.example.application.util.JsonMapper;
import com.example.domain.entity.*;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RiskService {

    private final RiskLimitRepository riskLimitRepository;
    private final StressScenarioRepository stressScenarioRepository;
    private final RiskSnapshotRepository riskSnapshotRepository;
    private final ExposureCreepEventRepository exposureCreepEventRepository;
    private final DrawdownAttributionRepository drawdownAttributionRepository;
    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;
    private final AIRiskAnalysisService aiRiskAnalysisService;

    @Transactional(readOnly = true)
    public RiskSummaryDTO getSummary() {
        RiskSnapshot snapshot = riskSnapshotRepository.findTopByOrderByCreatedAtDesc()
            .orElseGet(() -> RiskSnapshot.builder()
                .riskScore(new BigDecimal("35.0"))
                .correlation(new BigDecimal("0.42"))
                .valueAtRisk(new BigDecimal("12500"))
                .riskTreeJson(JsonMapper.toJson(Collections.emptyMap()))
                .build());

        return RiskSummaryDTO.builder()
            .riskScore(snapshot.getRiskScore())
            .correlation(snapshot.getCorrelation())
            .valueAtRisk(snapshot.getValueAtRisk())
            .riskTree(JsonMapper.fromJson(snapshot.getRiskTreeJson()))
            .calculatedAt(snapshot.getCreatedAt() != null ? snapshot.getCreatedAt() : LocalDateTime.now())
            .build();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRiskDecomposition() {
        log.debug("Calculating AI-powered risk decomposition from positions");
        
        try {
            Portfolio portfolio = portfolioRepository.findPrimaryPortfolio().orElse(null);
            if (portfolio == null) {
                return Map.of(
                    "assetRisks", Map.of(),
                    "aiInsights", Map.of(
                        "overallRisk", "UNKNOWN",
                        "riskScore", 0,
                        "insights", List.of("No portfolio found"),
                        "recommendations", List.of()
                    )
                );
            }

            List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
            if (positions.isEmpty()) {
                return Map.of(
                    "assetRisks", Map.of(),
                    "aiInsights", Map.of(
                        "overallRisk", "UNKNOWN",
                        "riskScore", 0,
                        "insights", List.of("No positions in portfolio"),
                        "recommendations", List.of("Add positions to begin risk analysis")
                    )
                );
            }
            
            // Calculate total portfolio value
            BigDecimal totalValue = BigDecimal.ZERO;
            for (Position p : positions) {
                totalValue = totalValue.add(p.calculateMarketValue());
            }
            
            // Calculate detailed risk metrics for each position using AI service
            Map<String, Map<String, Object>> assetRisks = new java.util.HashMap<>();
            
            for (Position position : positions) {
                if (position.getQuantity().compareTo(BigDecimal.ZERO) <= 0) continue;
                
                Map<String, Object> metrics = aiRiskAnalysisService.calculatePositionRiskMetrics(position, totalValue);
                assetRisks.put(position.getAsset().getTicker(), metrics);
            }
            
            // Generate AI-powered portfolio insights
            Map<String, Object> aiInsights = aiRiskAnalysisService.generateRiskInsights(positions, totalValue);
            
            // Build comprehensive response
            Map<String, Object> response = new java.util.HashMap<>();
            response.put("assetRisks", assetRisks);
            response.put("aiInsights", aiInsights);
            response.put("portfolioValue", totalValue.doubleValue());
            response.put("positionCount", positions.size());
            
            log.info("Risk decomposition completed: {} positions, risk score: {}", 
                positions.size(), aiInsights.get("riskScore"));
            
            return response;
        } catch (Exception e) {
            log.error("Error calculating risk decomposition", e);
            return Map.of(
                "assetRisks", Map.of(), 
                "error", e.getMessage(),
                "aiInsights", Map.of(
                    "overallRisk", "ERROR",
                    "riskScore", 0,
                    "insights", List.of("Error analyzing portfolio: " + e.getMessage()),
                    "recommendations", List.of()
                )
            );
        }
    }

    @Transactional
    public StressTestResultDTO runStressTest(StressTestRequestDTO request) {
        StressScenario scenario = StressScenario.builder()
            .name(request.getName() == null ? "Custom Scenario" : request.getName())
            .volatilityMultiplier(defaultIfNull(request.getVolatilityMultiplier(), new BigDecimal("1.0")))
            .correlationShift(defaultIfNull(request.getCorrelationShift(), BigDecimal.ZERO))
            .liquidityReductionPercent(defaultIfNull(request.getLiquidityReductionPercent(), BigDecimal.ZERO))
            .customFactorsJson(JsonMapper.toJson(request.getCustomFactors()))
            .build();

        StressScenario saved = stressScenarioRepository.save(scenario);

        List<StressTestResultRowDTO> results = request.getTickers() == null ?
            Collections.emptyList() :
            request.getTickers().stream()
                .map(ticker -> StressTestResultRowDTO.builder()
                    .ticker(ticker)
                    .scenarioResults(Map.of(
                        "volatility", saved.getVolatilityMultiplier(),
                        "correlation", saved.getCorrelationShift(),
                        "liquidity", saved.getLiquidityReductionPercent()))
                    .build())
                .collect(Collectors.toList());

        return StressTestResultDTO.builder()
            .scenarioId(saved.getId())
            .scenarioName(saved.getName())
            .results(results)
            .createdAt(saved.getCreatedAt())
            .build();
    }

    @Transactional(readOnly = true)
    public RiskLimitDTO getRiskLimits() {
        RiskLimit limit = riskLimitRepository.findAll().stream().findFirst()
            .orElseGet(this::defaultRiskLimit);

        return mapRiskLimit(limit);
    }

    @Transactional
    public RiskLimitDTO updateRiskLimits(RiskLimitDTO dto) {
        RiskLimit limit = riskLimitRepository.findAll().stream().findFirst()
            .orElseGet(this::defaultRiskLimit);

        limit.setMaxPositionSizePercent(dto.getMaxPositionSizePercent());
        limit.setMaxSectorExposurePercent(dto.getMaxSectorExposurePercent());
        limit.setMaxSingleStockRiskAmount(dto.getMaxSingleStockRiskAmount());
        limit.setMaxSingleStockRiskPercent(dto.getMaxSingleStockRiskPercent());
        limit.setDailyLossLimitAmount(dto.getDailyLossLimitAmount());
        limit.setDailyLossLimitPercent(dto.getDailyLossLimitPercent());
        limit.setRequireJournalForLargePositions(dto.isRequireJournalForLargePositions());
        limit.setRequireAgentReview(dto.isRequireAgentReview());
        limit.setBlockTradesDuringHalt(dto.isBlockTradesDuringHalt());
        limit.setWarnCorrelationPercent(dto.getWarnCorrelationPercent());
        limit.setWarnDrawdownPercent(dto.getWarnDrawdownPercent());

        RiskLimit saved = riskLimitRepository.save(limit);
        return mapRiskLimit(saved);
    }

    @Transactional(readOnly = true)
    public List<ExposureCreepDTO> getExposureCreepEvents() {
        return exposureCreepEventRepository.findAll().stream()
            .map(event -> ExposureCreepDTO.builder()
                .symbol(event.getSymbol())
                .startSize(event.getStartSize())
                .currentSize(event.getCurrentSize())
                .growthPercent(event.getGrowthPercent())
                .decisionCount(event.getDecisionCount())
                .detectedAt(event.getDetectedAt())
                .build())
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DrawdownAttributionDTO> getDrawdownAttribution() {
        return drawdownAttributionRepository.findAll().stream()
            .map(this::mapDrawdown)
            .collect(Collectors.toList());
    }

    private RiskLimit defaultRiskLimit() {
        return riskLimitRepository.save(RiskLimit.builder()
            .maxPositionSizePercent(new BigDecimal("15"))
            .maxSectorExposurePercent(new BigDecimal("35"))
            .maxSingleStockRiskAmount(new BigDecimal("25000"))
            .maxSingleStockRiskPercent(new BigDecimal("8"))
            .dailyLossLimitAmount(new BigDecimal("5000"))
            .dailyLossLimitPercent(new BigDecimal("3"))
            .requireJournalForLargePositions(true)
            .requireAgentReview(true)
            .blockTradesDuringHalt(true)
            .warnCorrelationPercent(new BigDecimal("70"))
            .warnDrawdownPercent(new BigDecimal("10"))
            .build());
    }

    private RiskLimitDTO mapRiskLimit(RiskLimit limit) {
        return RiskLimitDTO.builder()
            .maxPositionSizePercent(limit.getMaxPositionSizePercent())
            .maxSectorExposurePercent(limit.getMaxSectorExposurePercent())
            .maxSingleStockRiskAmount(limit.getMaxSingleStockRiskAmount())
            .maxSingleStockRiskPercent(limit.getMaxSingleStockRiskPercent())
            .dailyLossLimitAmount(limit.getDailyLossLimitAmount())
            .dailyLossLimitPercent(limit.getDailyLossLimitPercent())
            .requireJournalForLargePositions(limit.isRequireJournalForLargePositions())
            .requireAgentReview(limit.isRequireAgentReview())
            .blockTradesDuringHalt(limit.isBlockTradesDuringHalt())
            .warnCorrelationPercent(limit.getWarnCorrelationPercent())
            .warnDrawdownPercent(limit.getWarnDrawdownPercent())
            .updatedAt(limit.getUpdatedAt())
            .build();
    }

    private DrawdownAttributionDTO mapDrawdown(DrawdownAttribution attribution) {
        return DrawdownAttributionDTO.builder()
            .sourceType(attribution.getSourceType())
            .sourceKey(attribution.getSourceKey())
            .contributionPercent(attribution.getContributionPercent())
            .details(JsonMapper.fromJson(attribution.getDetailsJson()))
            .createdAt(attribution.getCreatedAt())
            .build();
    }

    private BigDecimal defaultIfNull(BigDecimal value, BigDecimal fallback) {
        return value == null ? fallback : value;
    }
}
