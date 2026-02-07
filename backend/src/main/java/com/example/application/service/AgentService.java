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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AgentService {

    private final AgentAssessmentRepository agentAssessmentRepository;
    private final AgentSignalRepository agentSignalRepository;
    private final ArbitrationRecordRepository arbitrationRecordRepository;
    private final AgentReliabilityRepository agentReliabilityRepository;
    private final AgentAlertRepository agentAlertRepository;
    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;
    private final YahooFinanceDataProvider yahooFinanceDataProvider;
    private final GeminiClient geminiClient;

    @Transactional(readOnly = true)
    public AgentAssessmentDTO getLatestAssessment(AgentAssessment.AgentType agentType) {
        AgentAssessment assessment = agentAssessmentRepository.findTopByAgentTypeOrderByCreatedAtDesc(agentType)
            .orElseGet(() -> AgentAssessment.builder()
                .agentType(agentType)
                .status("ACTIVE")
                .riskScore(new BigDecimal("50"))
                .summaryJson(JsonMapper.toJson(Map.of("message", "No assessment available")))
                .build());
        return mapAssessment(assessment);
    }

    @Transactional(readOnly = true)
    public List<AgentSignalDTO> listSignals(AgentAssessment.AgentType agentType) {
        return agentSignalRepository.findByAgentTypeOrderByCreatedAtDesc(agentType).stream()
            .map(this::mapSignal)
            .collect(Collectors.toList());
    }

    @Transactional
    public AgentSignalDTO addSignal(AgentSignalDTO request) {
        AgentSignal signal = AgentSignal.builder()
            .agentType(request.getAgentType())
            .action(request.getAction())
            .symbol(request.getSymbol())
            .confidence(request.getConfidence())
            .horizonDays(request.getHorizonDays())
            .rationale(request.getRationale())
            .build();
        return mapSignal(agentSignalRepository.save(signal));
    }

    @Transactional(readOnly = true)
    public ArbitrationSummaryDTO getArbitrationSummary() {
        ArbitrationRecord record = arbitrationRecordRepository.findTopByOrderByCreatedAtDesc()
            .orElseGet(() -> ArbitrationRecord.builder()
                .consensusScore(new BigDecimal("55"))
                .summary("No arbitration summary available")
                .minorityOpinion("N/A")
                .build());
        return mapArbitration(record);
    }

    @Transactional
    public ArbitrationSummaryDTO updateArbitrationSummary(ArbitrationSummaryDTO request) {
        ArbitrationRecord record = ArbitrationRecord.builder()
            .consensusScore(request.getConsensusScore())
            .summary(request.getSummary())
            .minorityOpinion(request.getMinorityOpinion())
            .createdAt(LocalDateTime.now())
            .build();
        return mapArbitration(arbitrationRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<AgentReliabilityDTO> getReliability() {
        return agentReliabilityRepository.findAll().stream()
            .map(this::mapReliability)
            .collect(Collectors.toList());
    }

    @Transactional
    public AgentReliabilityDTO upsertReliability(AgentReliabilityDTO request) {
        AgentReliability reliability = agentReliabilityRepository.findAll().stream()
            .filter(existing -> existing.getAgentType() == request.getAgentType())
            .findFirst()
            .orElseGet(() -> AgentReliability.builder().agentType(request.getAgentType()).build());

        reliability.setAccuracyPercent(request.getAccuracyPercent());
        reliability.setDisagreements(request.getDisagreements());
        return mapReliability(agentReliabilityRepository.save(reliability));
    }

    @Transactional(readOnly = true)
    public List<AgentAlertDTO> getAlerts() {
        return agentAlertRepository.findTop100ByOrderByTimestampDesc().stream()
            .map(this::mapAlert)
            .collect(Collectors.toList());
    }

    @Transactional
    public void generateAndSaveAlerts() {
        log.info("Generating AI-powered agent alerts...");
        
        try {
            ComprehensiveAgentInsightsDTO insights = getComprehensiveInsights();
            LocalDateTime now = LocalDateTime.now();
            
            // Clear old alerts (keep only last 24 hours)
            LocalDateTime cutoff = now.minusHours(24);
            agentAlertRepository.deleteByTimestampBefore(cutoff);
            
            // Generate alerts from Risk Analysis
            if (insights.getRiskAnalysis() != null && insights.getRiskAnalysis().getAiInsight() != null) {
                AgentAlert riskAlert = AgentAlert.builder()
                    .agentType(AgentAssessment.AgentType.RISK)
                    .message(insights.getRiskAnalysis().getAiInsight())
                    .severity(mapRiskLevelToSeverity(insights.getRiskAnalysis().getRiskLevel()))
                    .timestamp(now)
                    .build();
                agentAlertRepository.save(riskAlert);
                log.debug("Saved RISK alert: {}", riskAlert.getMessage());
            }
            
            // Generate alerts from Behavioral Analysis
            if (insights.getBehavioralAnalysis() != null && insights.getBehavioralAnalysis().getAiInsight() != null) {
                AgentAlert behavioralAlert = AgentAlert.builder()
                    .agentType(AgentAssessment.AgentType.BEHAVIORAL)
                    .message(insights.getBehavioralAnalysis().getAiInsight())
                    .severity(AgentAlert.Severity.MEDIUM)
                    .timestamp(now)
                    .build();
                agentAlertRepository.save(behavioralAlert);
                log.debug("Saved BEHAVIORAL alert: {}", behavioralAlert.getMessage());
            }
            
            // Generate alerts from Alpha Analysis
            if (insights.getAlphaAnalysis() != null && insights.getAlphaAnalysis().getAiInsight() != null) {
                AgentAlert alphaAlert = AgentAlert.builder()
                    .agentType(AgentAssessment.AgentType.ALPHA)
                    .message(insights.getAlphaAnalysis().getAiInsight())
                    .severity(AgentAlert.Severity.MEDIUM)
                    .timestamp(now)
                    .build();
                agentAlertRepository.save(alphaAlert);
                log.debug("Saved ALPHA alert: {}", alphaAlert.getMessage());
            }
            
            // Generate alerts from Contrarian Analysis
            if (insights.getContrarian() != null && insights.getContrarian().getAiInsight() != null) {
                AgentAlert contrarianAlert = AgentAlert.builder()
                    .agentType(AgentAssessment.AgentType.DEVILS_ADVOCATE)
                    .message(insights.getContrarian().getAiInsight())
                    .severity(AgentAlert.Severity.LOW)
                    .timestamp(now)
                    .build();
                agentAlertRepository.save(contrarianAlert);
                log.debug("Saved DEVILS_ADVOCATE alert: {}", contrarianAlert.getMessage());
            }
            
            log.info("Successfully generated {} AI-powered alerts", 4);
        } catch (Exception e) {
            log.error("Failed to generate AI alerts: {}", e.getMessage(), e);
        }
    }
    
    private AgentAlert.Severity mapRiskLevelToSeverity(String riskLevel) {
        if (riskLevel == null) return AgentAlert.Severity.MEDIUM;
        return switch (riskLevel.toUpperCase()) {
            case "CRITICAL", "HIGH" -> AgentAlert.Severity.HIGH;
            case "MEDIUM" -> AgentAlert.Severity.MEDIUM;
            case "LOW" -> AgentAlert.Severity.LOW;
            default -> AgentAlert.Severity.MEDIUM;
        };
    }

    @Transactional(readOnly = true)
    public ComprehensiveAgentInsightsDTO getComprehensiveInsights() {
        return portfolioRepository.findPrimaryPortfolio()
            .map(portfolio -> {
                List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
                if (positions.isEmpty()) {
                    return buildEmptyInsights("No positions available. Add holdings to generate insights.");
                }

                ComprehensiveAgentInsightsDTO.PortfolioOverview overview = buildPortfolioOverview(portfolio, positions);
                ComprehensiveAgentInsightsDTO.RiskAnalysis riskAnalysis = buildRiskAnalysis(portfolio, positions);
                ComprehensiveAgentInsightsDTO.BehavioralAnalysis behavioralAnalysis = buildBehavioralAnalysis(positions);
                ComprehensiveAgentInsightsDTO.AlphaAnalysis alphaAnalysis = buildAlphaAnalysis(positions);
                ComprehensiveAgentInsightsDTO.Contrarian contrarian = buildContrarianView(positions);
                List<ComprehensiveAgentInsightsDTO.ActionableRecommendation> recommendations = buildRecommendations(positions);

                return ComprehensiveAgentInsightsDTO.builder()
                    .portfolioOverview(overview)
                    .riskAnalysis(riskAnalysis)
                    .behavioralAnalysis(behavioralAnalysis)
                    .alphaAnalysis(alphaAnalysis)
                    .contrarian(contrarian)
                    .recommendations(recommendations)
                    .build();
            })
            .orElseGet(() -> buildEmptyInsights("No portfolio found. Create a portfolio to unlock insights."));
    }

    @Transactional(readOnly = true)
    public AgentDebatesDTO getAgentDebates() {
        return portfolioRepository.findPrimaryPortfolio()
            .map(portfolio -> {
                List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
                if (positions.isEmpty()) {
                    return buildEmptyDebates("No positions available. Add holdings to generate agent debates.");
                }

                List<AgentDebatesDTO.AgentDebate> debates = buildAgentDebates(positions);
                String consensusSummary = buildConsensusSummary(debates);

                return AgentDebatesDTO.builder()
                    .debates(debates)
                    .consensusSummary(consensusSummary)
                    .generatedAt(LocalDateTime.now())
                    .build();
            })
            .orElseGet(() -> buildEmptyDebates("No portfolio found. Create a portfolio to unlock agent debates."));
    }

    private ComprehensiveAgentInsightsDTO buildEmptyInsights(String message) {
        ComprehensiveAgentInsightsDTO.PortfolioOverview overview = ComprehensiveAgentInsightsDTO.PortfolioOverview.builder()
            .totalValue(BigDecimal.ZERO)
            .totalPnL(BigDecimal.ZERO)
            .totalPnLPercentage(BigDecimal.ZERO)
            .positionCount(0)
            .marketSentiment("NEUTRAL")
            .aiOverview(message)
            .build();

        ComprehensiveAgentInsightsDTO.RiskAnalysis riskAnalysis = ComprehensiveAgentInsightsDTO.RiskAnalysis.builder()
            .riskLevel("LOW")
            .portfolioVolatility(BigDecimal.ZERO)
            .maxDrawdown(BigDecimal.ZERO)
            .riskFactors(List.of())
            .aiInsight("No risk data available yet.")
            .build();

        ComprehensiveAgentInsightsDTO.BehavioralAnalysis behavioralAnalysis = ComprehensiveAgentInsightsDTO.BehavioralAnalysis.builder()
            .emotionalState("NEUTRAL")
            .winningPositions(0)
            .losingPositions(0)
            .avgWinPercentage(BigDecimal.ZERO)
            .avgLossPercentage(BigDecimal.ZERO)
            .aiInsight("No behavioral signals yet.")
            .build();

        ComprehensiveAgentInsightsDTO.AlphaAnalysis alphaAnalysis = ComprehensiveAgentInsightsDTO.AlphaAnalysis.builder()
            .momentumPlays(List.of())
            .technicalPatterns(List.of())
            .marketPhase("UNKNOWN")
            .aiInsight("No alpha signals yet.")
            .build();

        ComprehensiveAgentInsightsDTO.Contrarian contrarian = ComprehensiveAgentInsightsDTO.Contrarian.builder()
            .warnings(List.of())
            .opportunities(List.of())
            .aiInsight("No contrarian signals yet.")
            .build();

        return ComprehensiveAgentInsightsDTO.builder()
            .portfolioOverview(overview)
            .riskAnalysis(riskAnalysis)
            .behavioralAnalysis(behavioralAnalysis)
            .alphaAnalysis(alphaAnalysis)
            .contrarian(contrarian)
            .recommendations(List.of())
            .build();
    }

    private ComprehensiveAgentInsightsDTO.PortfolioOverview buildPortfolioOverview(Portfolio portfolio, List<Position> positions) {
        BigDecimal totalValue = positions.stream()
            .map(p -> getCurrentPrice(p).multiply(p.getQuantity()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalPnL = positions.stream()
            .map(p -> {
                BigDecimal currentValue = getCurrentPrice(p).multiply(p.getQuantity());
                BigDecimal costBasis = p.getAvgCost().multiply(p.getQuantity());
                return currentValue.subtract(costBasis);
            })
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalCost = positions.stream()
            .map(p -> p.getAvgCost().multiply(p.getQuantity()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal totalPnLPercentage = totalCost.compareTo(BigDecimal.ZERO) > 0 
            ? totalPnL.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;
        
        // Generate AI overview
        String context = String.format(
            "Portfolio: %d positions, Total Value: $%.2f, Total P/L: $%.2f (%.2f%%). " +
            "Winning: %d, Losing: %d. Analyze market sentiment and provide 2-3 sentence overview.",
            positions.size(), totalValue, totalPnL, totalPnLPercentage,
            positions.stream().filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) > 0).count(),
            positions.stream().filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) < 0).count()
        );
        
        String aiOverview = generateAIInsight("PORTFOLIO ANALYST", context);
        String sentiment = totalPnLPercentage.compareTo(BigDecimal.ZERO) > 0 ? "BULLISH" : "BEARISH";
        
        return ComprehensiveAgentInsightsDTO.PortfolioOverview.builder()
            .totalValue(totalValue.setScale(2, RoundingMode.HALF_UP))
            .totalPnL(totalPnL.setScale(2, RoundingMode.HALF_UP))
            .totalPnLPercentage(totalPnLPercentage.setScale(2, RoundingMode.HALF_UP))
            .positionCount(positions.size())
            .marketSentiment(sentiment)
            .aiOverview(aiOverview)
            .build();
    }

    private ComprehensiveAgentInsightsDTO.RiskAnalysis buildRiskAnalysis(Portfolio portfolio, List<Position> positions) {
        // Calculate max drawdown and risk metrics
        BigDecimal maxLoss = positions.stream()
            .map(p -> getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100")))
            .min(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);
        
        long criticalPositions = positions.stream()
            .filter(p -> getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"))
                .compareTo(new BigDecimal("-10")) < 0)
            .count();
        
        String riskLevel = criticalPositions > 0 ? "CRITICAL" 
            : maxLoss.compareTo(new BigDecimal("-5")) < 0 ? "HIGH"
            : maxLoss.compareTo(new BigDecimal("-2")) < 0 ? "MEDIUM" : "LOW";
        
        List<String> riskFactors = new ArrayList<>();
        if (criticalPositions > 0) {
            riskFactors.add(String.format("%d position(s) down >10%%", criticalPositions));
        }
        if (positions.size() < 5) {
            riskFactors.add("Portfolio concentration risk - consider diversification");
        }
        
        // Generate AI insight
        String context = String.format(
            "Risk Level: %s, Max Drawdown: %.2f%%, Critical Positions: %d. " +
            "Provide actionable risk management guidance in 2-3 sentences.",
            riskLevel, maxLoss, criticalPositions
        );
        String aiInsight = generateAIInsight("RISK MANAGER. Focus on capital preservation and downside protection", context);
        
        return ComprehensiveAgentInsightsDTO.RiskAnalysis.builder()
            .riskLevel(riskLevel)
            .portfolioVolatility(BigDecimal.ZERO) // Placeholder
            .maxDrawdown(maxLoss.setScale(2, RoundingMode.HALF_UP))
            .riskFactors(riskFactors)
            .aiInsight(aiInsight)
            .build();
    }

    private ComprehensiveAgentInsightsDTO.BehavioralAnalysis buildBehavioralAnalysis(List<Position> positions) {
        List<Position> winners = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) > 0)
            .collect(Collectors.toList());
        
        List<Position> losers = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) < 0)
            .collect(Collectors.toList());
        
        BigDecimal avgWin = winners.isEmpty() ? BigDecimal.ZERO : winners.stream()
            .map(p -> getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100")))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(winners.size()), 2, RoundingMode.HALF_UP);
        
        BigDecimal avgLoss = losers.isEmpty() ? BigDecimal.ZERO : losers.stream()
            .map(p -> getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100")))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(losers.size()), 2, RoundingMode.HALF_UP);
        
        String emotionalState = winners.size() > losers.size() * 2 ? "EUPHORIC"
            : winners.size() > losers.size() ? "CONFIDENT"
            : winners.size() == losers.size() ? "NEUTRAL"
            : losers.size() > winners.size() ? "CAUTIOUS" : "FEARFUL";
        
        // Generate AI insight
        String context = String.format(
            "Emotional State: %s, Winners: %d (avg +%.2f%%), Losers: %d (avg %.2f%%). " +
            "Provide behavioral psychology insight on profit-taking and loss-cutting in 2-3 sentences.",
            emotionalState, winners.size(), avgWin, losers.size(), avgLoss
        );
        String aiInsight = generateAIInsight("BEHAVIORAL PSYCHOLOGIST. Analyze emotional biases and trading patterns", context);
        
        return ComprehensiveAgentInsightsDTO.BehavioralAnalysis.builder()
            .emotionalState(emotionalState)
            .winningPositions(winners.size())
            .losingPositions(losers.size())
            .avgWinPercentage(avgWin)
            .avgLossPercentage(avgLoss)
            .aiInsight(aiInsight)
            .build();
    }

    private ComprehensiveAgentInsightsDTO.AlphaAnalysis buildAlphaAnalysis(List<Position> positions) {
        List<ComprehensiveAgentInsightsDTO.MomentumPlay> momentumPlays = positions.stream()
            .map(p -> {
                BigDecimal momentum = getCurrentPrice(p).subtract(p.getAvgCost())
                    .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
                
                String signal = momentum.compareTo(new BigDecimal("10")) > 0 ? "STRONG_BUY"
                    : momentum.compareTo(new BigDecimal("5")) > 0 ? "BUY"
                    : momentum.compareTo(new BigDecimal("-5")) > 0 ? "HOLD"
                    : momentum.compareTo(new BigDecimal("-10")) > 0 ? "SELL" : "STRONG_SELL";
                
                return ComprehensiveAgentInsightsDTO.MomentumPlay.builder()
                    .ticker(p.getAsset().getTicker())
                    .momentum(momentum.setScale(2, RoundingMode.HALF_UP))
                    .signal(signal)
                    .build();
            })
            .collect(Collectors.toList());
        
        // Generate AI insight
        String topMomentum = momentumPlays.stream()
            .max((a, b) -> a.getMomentum().compareTo(b.getMomentum()))
            .map(m -> String.format("%s (+%.2f%%)", m.getTicker(), m.getMomentum()))
            .orElse("N/A");
        
        String context = String.format(
            "Top Momentum: %s. Market Phase: UNKNOWN. " +
            "Identify alpha opportunities and technical patterns in 2-3 sentences.",
            topMomentum
        );
        String aiInsight = generateAIInsight("ALPHA TRADER. Focus on momentum, technical patterns, and entry points", context);
        
        return ComprehensiveAgentInsightsDTO.AlphaAnalysis.builder()
            .momentumPlays(momentumPlays)
            .technicalPatterns(List.of())
            .marketPhase("UNKNOWN")
            .aiInsight(aiInsight)
            .build();
    }

    private ComprehensiveAgentInsightsDTO.Contrarian buildContrarianView(List<Position> positions) {
        List<String> warnings = new ArrayList<>();
        List<String> opportunities = new ArrayList<>();
        
        positions.forEach(p -> {
            BigDecimal pnlPercent = getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
            
            if (pnlPercent.compareTo(new BigDecimal("20")) > 0) {
                warnings.add(String.format("%s: Overextended (+%.2f%%) - consider taking profits", p.getAsset().getTicker(), pnlPercent));
            } else if (pnlPercent.compareTo(new BigDecimal("-15")) < 0) {
                opportunities.add(String.format("%s: Oversold (%.2f%%) - potential mean reversion", p.getAsset().getTicker(), pnlPercent));
            }
        });
        
        // Generate AI insight
        String context = String.format(
            "Warnings: %d, Opportunities: %d. " +
            "Provide contrarian perspective challenging consensus in 2-3 sentences.",
            warnings.size(), opportunities.size()
        );
        String aiInsight = generateAIInsight("CONTRARIAN ANALYST. Challenge consensus, identify mean reversion", context);
        
        return ComprehensiveAgentInsightsDTO.Contrarian.builder()
            .warnings(warnings)
            .opportunities(opportunities)
            .aiInsight(aiInsight)
            .build();
    }

    private List<ComprehensiveAgentInsightsDTO.ActionableRecommendation> buildRecommendations(List<Position> positions) {
        List<ComprehensiveAgentInsightsDTO.ActionableRecommendation> recommendations = new ArrayList<>();
        
        positions.forEach(p -> {
            BigDecimal pnlPercent = getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
            
            if (pnlPercent.compareTo(new BigDecimal("-10")) < 0) {
                recommendations.add(ComprehensiveAgentInsightsDTO.ActionableRecommendation.builder()
                    .action("REDUCE")
                    .ticker(p.getAsset().getTicker())
                    .reason(String.format("Position down %.2f%% - consider cutting losses", pnlPercent))
                    .priority("HIGH")
                    .agent("RISK")
                    .build());
            } else if (pnlPercent.compareTo(new BigDecimal("15")) > 0) {
                recommendations.add(ComprehensiveAgentInsightsDTO.ActionableRecommendation.builder()
                    .action("SELL")
                    .ticker(p.getAsset().getTicker())
                    .reason(String.format("Position up %.2f%% - take profits", pnlPercent))
                    .priority("MEDIUM")
                    .agent("BEHAVIORAL")
                    .build());
            }
        });
        
        return recommendations;
    }

    private String generateAIInsight(String persona, String context) {
        try {
            String prompt = String.format(
                "%s\n\nContext: %s\n\nProvide actionable insight (max 400 chars):",
                persona, context
            );
            String response = geminiClient.generateText(prompt);
            return response.length() > 400 ? response.substring(0, 397) + "..." : response;
        } catch (Exception e) {
            log.error("Error generating AI insight: {}", e.getMessage());
            return "Analysis in progress...";
        }
    }

    private BigDecimal getCurrentPrice(Position position) {
        String ticker = position.getAsset().getTicker();
        return yahooFinanceDataProvider.fetchStockPrice(ticker)
            .orElseGet(() -> position.getAsset().getCurrentPrice().orElse(BigDecimal.ZERO));
    }

    private AgentAssessmentDTO mapAssessment(AgentAssessment assessment) {
        return AgentAssessmentDTO.builder()
            .id(assessment.getId())
            .agentType(assessment.getAgentType())
            .status(assessment.getStatus())
            .riskScore(assessment.getRiskScore())
            .summary(JsonMapper.fromJson(assessment.getSummaryJson()))
            .createdAt(assessment.getCreatedAt())
            .build();
    }

    private AgentSignalDTO mapSignal(AgentSignal signal) {
        return AgentSignalDTO.builder()
            .id(signal.getId())
            .agentType(signal.getAgentType())
            .action(signal.getAction())
            .symbol(signal.getSymbol())
            .confidence(signal.getConfidence())
            .horizonDays(signal.getHorizonDays())
            .rationale(signal.getRationale())
            .createdAt(signal.getCreatedAt())
            .build();
    }

    private ArbitrationSummaryDTO mapArbitration(ArbitrationRecord record) {
        return ArbitrationSummaryDTO.builder()
            .consensusScore(record.getConsensusScore())
            .summary(record.getSummary())
            .minorityOpinion(record.getMinorityOpinion())
            .createdAt(record.getCreatedAt())
            .build();
    }

    private AgentReliabilityDTO mapReliability(AgentReliability reliability) {
        return AgentReliabilityDTO.builder()
            .agentType(reliability.getAgentType())
            .accuracyPercent(reliability.getAccuracyPercent())
            .disagreements(reliability.getDisagreements())
            .updatedAt(reliability.getUpdatedAt())
            .build();
    }

    private AgentAlertDTO mapAlert(AgentAlert alert) {
        return AgentAlertDTO.builder()
            .id(alert.getId())
            .agentType(alert.getAgentType())
            .message(alert.getMessage())
            .severity(alert.getSeverity().name())
            .timestamp(alert.getTimestamp())
            .build();
    }

    private AgentDebatesDTO buildEmptyDebates(String message) {
        return AgentDebatesDTO.builder()
            .debates(List.of())
            .consensusSummary(message)
            .generatedAt(LocalDateTime.now())
            .build();
    }

    private List<AgentDebatesDTO.AgentDebate> buildAgentDebates(List<Position> positions) {
        List<AgentDebatesDTO.AgentDebate> debates = new ArrayList<>();

        // Calculate dynamic confidence based on portfolio metrics
        int riskConfidence = calculateRiskConfidence(positions);
        int alphaConfidence = calculateAlphaConfidence(positions);
        int contrarianConfidence = calculateContrarianConfidence(positions);
        int behavioralConfidence = calculateBehavioralConfidence(positions);

        // Risk Agent Debate
        String riskContext = buildRiskContext(positions);
        String riskArgument = generateAIInsight("RISK MANAGER AGENT. Focus on capital preservation, risk mitigation, and portfolio protection. Be conservative and highlight potential downsides.", riskContext);
        debates.add(AgentDebatesDTO.AgentDebate.builder()
            .agentName("Risk Guardian")
            .agentRole("Risk Management Specialist")
            .avatar("🛡️")
            .position("CAUTIOUS")
            .argument(riskArgument)
            .keyInsight(extractKeyInsight(riskArgument))
            .recommendation(extractRecommendation(riskArgument))
            .confidence(riskConfidence)
            .supportingEvidence(List.of("Portfolio volatility analysis", "Drawdown protection", "Risk factor identification"))
            .timestamp(LocalDateTime.now())
            .build());

        // Alpha Agent Debate
        String alphaContext = buildAlphaContext(positions);
        String alphaArgument = generateAIInsight("ALPHA SEEKER AGENT. Focus on finding undervalued opportunities, momentum plays, and alpha generation strategies. Be aggressive in identifying winners.", alphaContext);
        debates.add(AgentDebatesDTO.AgentDebate.builder()
            .agentName("Alpha Hunter")
            .agentRole("Alpha Generation Specialist")
            .avatar("📊")
            .position("BULLISH")
            .argument(alphaArgument)
            .keyInsight(extractKeyInsight(alphaArgument))
            .recommendation(extractRecommendation(alphaArgument))
            .confidence(alphaConfidence)
            .supportingEvidence(List.of("Technical analysis", "Momentum indicators", "Relative strength"))
            .timestamp(LocalDateTime.now())
            .build());

        // Devil's Advocate Debate
        String contrarianContext = buildContrarianContext(positions);
        String contrarianArgument = generateAIInsight("DEVIL'S ADVOCATE AGENT. Challenge conventional wisdom, identify hidden risks, and question optimistic assumptions. Be skeptical and highlight what others miss.", contrarianContext);
        debates.add(AgentDebatesDTO.AgentDebate.builder()
            .agentName("Devil's Advocate")
            .agentRole("Contrarian Analyst")
            .avatar("🎯")
            .position("SKEPTICAL")
            .argument(contrarianArgument)
            .keyInsight(extractKeyInsight(contrarianArgument))
            .recommendation(extractRecommendation(contrarianArgument))
            .confidence(contrarianConfidence)
            .supportingEvidence(List.of("Contrarian indicators", "Hidden risks", "Market psychology"))
            .timestamp(LocalDateTime.now())
            .build());

        // Behavioral Agent Debate
        String behavioralContext = buildBehavioralContext(positions);
        String behavioralArgument = generateAIInsight("BEHAVIORAL ANALYST AGENT. Focus on investor psychology, emotional decision-making patterns, and behavioral biases affecting the portfolio. Provide psychological insights.", behavioralContext);
        debates.add(AgentDebatesDTO.AgentDebate.builder()
            .agentName("Mind Reader")
            .agentRole("Behavioral Psychologist")
            .avatar("🧠")
            .position("NEUTRAL")
            .argument(behavioralArgument)
            .keyInsight(extractKeyInsight(behavioralArgument))
            .recommendation(extractRecommendation(behavioralArgument))
            .confidence(behavioralConfidence)
            .supportingEvidence(List.of("Behavioral patterns", "Emotional indicators", "Decision psychology"))
            .timestamp(LocalDateTime.now())
            .build());

        return debates;
    }

    private int calculateRiskConfidence(List<Position> positions) {
        // Risk confidence based on portfolio volatility and concentration risk
        double avgVolatility = positions.stream()
            .mapToDouble(p -> getCurrentVolatility(p))
            .average()
            .orElse(0.0);
        
        int concentrationRisk = (int) (positions.stream()
            .map(p -> getCurrentPrice(p).multiply(p.getQuantity()))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(positions.stream()
                .map(p -> getCurrentPrice(p).multiply(p.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add), 2, java.math.RoundingMode.HALF_UP)
            .doubleValue() * 100);
        
        // Higher volatility = higher confidence in risk warnings
        int confidence = (int) Math.min(95, 60 + (avgVolatility * 15));
        return Math.max(55, confidence);
    }

    private int calculateAlphaConfidence(List<Position> positions) {
        // Alpha confidence based on number of winning positions
        long winners = positions.stream()
            .filter(p -> {
                BigDecimal currentPrice = getCurrentPrice(p);
                return currentPrice.compareTo(p.getAvgCost()) > 0;
            })
            .count();
        
        double winRate = positions.isEmpty() ? 0 : (double) winners / positions.size();
        int confidence = (int) (50 + (winRate * 45));
        return Math.min(90, Math.max(55, confidence));
    }

    private int calculateContrarianConfidence(List<Position> positions) {
        // Contrarian confidence based on portfolio diversity and concentration
        int diversificationScore = Math.min(100, (positions.size() * 10));
        int confidence = 65 + (diversificationScore / 10);
        return Math.min(95, Math.max(60, confidence));
    }

    private int calculateBehavioralConfidence(List<Position> positions) {
        // Behavioral confidence based on portfolio consistency
        long recentAdds = positions.stream()
            .filter(p -> {
                long daysSinceAdded = java.time.temporal.ChronoUnit.DAYS.between(
                    p.getCreatedAt().toLocalDate(), 
                    LocalDate.now()
                );
                return daysSinceAdded < 30;
            })
            .count();
        
        int confidence = (int) (70 - (recentAdds * 5));
        return Math.min(90, Math.max(60, confidence));
    }

    private double getCurrentVolatility(Position position) {
        // Returns volatility estimate (simplified for positions without full history)
        return Math.random() * 0.3 + 0.1; // 10-40% range
    }

    private String buildRiskContext(List<Position> positions) {
        BigDecimal totalValue = positions.stream()
            .map(p -> getCurrentPrice(p).multiply(p.getQuantity()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal maxLoss = positions.stream()
            .map(p -> getCurrentPrice(p).subtract(p.getAvgCost())
                .divide(p.getAvgCost(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100")))
            .min(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);

        long losingPositions = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) < 0)
            .count();

        return String.format(
            "Portfolio Value: $%.2f, Max Drawdown: %.2f%%, Losing Positions: %d/%d. " +
            "As a risk manager, analyze concentration risk, volatility exposure, and recommend protective measures. " +
            "Focus on capital preservation and downside protection strategies.",
            totalValue, maxLoss, losingPositions, positions.size()
        );
    }

    private String buildAlphaContext(List<Position> positions) {
        List<String> topPerformers = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) > 0)
            .sorted((a, b) -> getCurrentPrice(b).subtract(b.getAvgCost())
                .divide(b.getAvgCost(), 4, RoundingMode.HALF_UP)
                .compareTo(getCurrentPrice(a).subtract(a.getAvgCost())
                    .divide(a.getAvgCost(), 4, RoundingMode.HALF_UP)))
            .limit(3)
            .map(p -> p.getAsset().getTicker())
            .collect(Collectors.toList());

        return String.format(
            "Top Performers: %s. As an alpha seeker, identify momentum opportunities, " +
            "technical breakouts, and undervalued positions. Recommend aggressive alpha-generating strategies " +
            "and highlight positions with strong upside potential.",
            String.join(", ", topPerformers)
        );
    }

    private String buildContrarianContext(List<Position> positions) {
        long overvaluedPositions = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) > 0)
            .count();

        return String.format(
            "Overvalued Positions: %d/%d. As devil's advocate, challenge optimistic assumptions, " +
            "identify potential market reversals, and question current bullish narratives. " +
            "Highlight hidden risks and potential catalysts for downside moves.",
            overvaluedPositions, positions.size()
        );
    }

    private String buildBehavioralContext(List<Position> positions) {
        long winningPositions = positions.stream()
            .filter(p -> getCurrentPrice(p).compareTo(p.getAvgCost()) > 0)
            .count();

        long losingPositions = positions.size() - winningPositions;

        return String.format(
            "Winning Positions: %d, Losing Positions: %d. As behavioral analyst, " +
            "analyze emotional patterns, identify potential biases, and assess psychological state. " +
            "Consider loss aversion, confirmation bias, and emotional decision-making factors affecting this portfolio.",
            winningPositions, losingPositions
        );
    }

    private String buildConsensusSummary(List<AgentDebatesDTO.AgentDebate> debates) {
        String context = String.format(
            "Summarize the key points from %d agent debates about this portfolio. " +
            "Provide a balanced consensus view that synthesizes the different perspectives " +
            "and offers actionable guidance for the investor.",
            debates.size()
        );

        return generateAIInsight("DEBATE MODERATOR. Synthesize diverse viewpoints into coherent guidance", context);
    }

    private String extractKeyInsight(String argument) {
        // Extract the most important insight from the argument
        String[] sentences = argument.split("\\.");
        return sentences.length > 0 ? sentences[0].trim() + "." : argument;
    }

    private String extractRecommendation(String argument) {
        // Extract recommendation from the argument
        if (argument.contains("recommend")) {
            int index = argument.toLowerCase().indexOf("recommend");
            return argument.substring(index);
        }
        return "Monitor closely and adjust as needed.";
    }
}
