package com.example.application.service;

import com.example.domain.entity.AgentAlert;
import com.example.domain.entity.AgentAssessment;
import com.example.domain.entity.Portfolio;
import com.example.domain.entity.Position;
import com.example.domain.repository.AgentAlertRepository;
import com.example.domain.repository.PortfolioRepository;
import com.example.domain.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Generates intelligent agent alerts based on real portfolio data
 * Runs every 30 seconds to analyze positions and generate relevant alerts
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentAlertGeneratorService {

    private final AgentAlertRepository agentAlertRepository;
    private final PortfolioRepository portfolioRepository;
    private final PositionRepository positionRepository;
    private final YahooFinanceDataProvider yahooFinanceDataProvider;
    private final GeminiClient geminiClient;

    private static final BigDecimal RISK_LOSS_THRESHOLD = new BigDecimal("-5"); // -5%
    private static final BigDecimal RISK_MAJOR_LOSS_THRESHOLD = new BigDecimal("-10"); // -10%
    private static final BigDecimal BEHAVIOR_GAIN_THRESHOLD = new BigDecimal("10"); // 10%
    private static final BigDecimal TREND_MOMENTUM_THRESHOLD = new BigDecimal("5"); // 5%

    /**
     * Generate alerts every 30 seconds based on portfolio analysis
     */
    @Scheduled(fixedRate = 30000, initialDelay = 15000)
    @Transactional
    public void generateAlerts() {
        try {
            log.debug("Generating agent alerts...");

            Portfolio portfolio = portfolioRepository.findPrimaryPortfolio().orElse(null);
            if (portfolio == null) {
                return;
            }

            List<Position> positions = positionRepository.findAllByPortfolioId(portfolio.getId());
            if (positions.isEmpty()) {
                return;
            }

            // Clear old alerts (keep only last 100)
            clearOldAlerts();

            // Analyze positions and generate alerts
            for (Position position : positions) {
                analyzePosition(position);
            }

            // Generate portfolio-level alerts
            analyzePortfolio(portfolio, positions);

        } catch (Exception e) {
            log.error("Error generating agent alerts: {}", e.getMessage(), e);
        }
    }

    private void analyzePosition(Position position) {
        if (!position.hasHoldings()) {
            return;
        }

        String symbol = position.getAsset().getTicker();
        BigDecimal currentPrice = yahooFinanceDataProvider.fetchStockPrice(symbol)
            .orElse(position.getAvgCost());

        BigDecimal costBasis = position.calculateTotalCost();
        BigDecimal marketValue = position.getQuantity().multiply(currentPrice);
        BigDecimal unrealizedPnL = marketValue.subtract(costBasis);
        BigDecimal returnPercentage = costBasis.compareTo(BigDecimal.ZERO) > 0
            ? unrealizedPnL.divide(costBasis, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        BigDecimal positionSize = position.getQuantity();
        BigDecimal exposureAmount = marketValue;

        // Build context for AI
        String analysisContext = String.format(
            "Position Analysis for %s:\n" +
            "- Current Price: $%.2f\n" +
            "- Entry Price: $%.2f\n" +
            "- Quantity: %.0f shares\n" +
            "- Market Value: $%.2f\n" +
            "- Cost Basis: $%.2f\n" +
            "- Unrealized P/L: $%.2f (%.2f%%)\n" +
            "- Total Exposure: $%.2f",
            symbol, currentPrice, position.getAvgCost(), positionSize,
            marketValue, costBasis, unrealizedPnL, returnPercentage, exposureAmount
        );

        // Generate AI-powered insights for different agent types based on performance
        if (returnPercentage.compareTo(RISK_MAJOR_LOSS_THRESHOLD) < 0) {
            generateAIAlert(AgentAssessment.AgentType.RISK, symbol, analysisContext, 
                "Provide a critical risk assessment with specific stop-loss levels and exit strategies.", 
                AgentAlert.Severity.HIGH);
        } else if (returnPercentage.compareTo(RISK_LOSS_THRESHOLD) < 0) {
            generateAIAlert(AgentAssessment.AgentType.RISK, symbol, analysisContext,
                "Analyze the declining position and recommend risk management tactics including break-even targets.",
                AgentAlert.Severity.MEDIUM);
        }

        if (returnPercentage.compareTo(BEHAVIOR_GAIN_THRESHOLD) > 0) {
            generateAIAlert(AgentAssessment.AgentType.BEHAVIORAL, symbol, analysisContext,
                "Analyze profit-taking opportunities with specific recommendations for partial sells and trailing stops.",
                AgentAlert.Severity.MEDIUM);
        }

        if (returnPercentage.compareTo(TREND_MOMENTUM_THRESHOLD) > 0) {
            generateAIAlert(AgentAssessment.AgentType.ALPHA, symbol, analysisContext,
                "Provide technical momentum analysis with resistance levels and continuation probabilities.",
                AgentAlert.Severity.LOW);
        } else if (returnPercentage.compareTo(RISK_LOSS_THRESHOLD) < 0) {
            generateAIAlert(AgentAssessment.AgentType.ALPHA, symbol, analysisContext,
                "Analyze the downtrend with support levels and reversal potential.",
                AgentAlert.Severity.MEDIUM);
        }

        if (returnPercentage.compareTo(new BigDecimal("20")) > 0 || 
            returnPercentage.compareTo(new BigDecimal("-15")) < 0) {
            generateAIAlert(AgentAssessment.AgentType.DEVILS_ADVOCATE, symbol, analysisContext,
                "Provide contrarian perspective on this extreme position movement with mean reversion analysis.",
                AgentAlert.Severity.LOW);
        }
    }

    private void analyzePortfolio(Portfolio portfolio, List<Position> positions) {
        BigDecimal totalMarketValue = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        int losers = 0;
        int winners = 0;
        BigDecimal maxLoss = BigDecimal.ZERO;
        BigDecimal maxGain = BigDecimal.ZERO;
        String worstPerformer = "";
        String bestPerformer = "";

        for (Position position : positions) {
            if (position.hasHoldings()) {
                totalCost = totalCost.add(position.calculateTotalCost());
                
                BigDecimal currentPrice = yahooFinanceDataProvider.fetchStockPrice(position.getAsset().getTicker())
                    .orElse(position.getAvgCost());
                
                BigDecimal marketValue = position.getQuantity().multiply(currentPrice);
                totalMarketValue = totalMarketValue.add(marketValue);

                BigDecimal positionPnL = marketValue.subtract(position.calculateTotalCost());
                BigDecimal positionReturn = position.calculateTotalCost().compareTo(BigDecimal.ZERO) > 0
                    ? positionPnL.divide(position.calculateTotalCost(), 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                    : BigDecimal.ZERO;

                if (positionPnL.compareTo(BigDecimal.ZERO) < 0) {
                    losers++;
                    if (positionReturn.compareTo(maxLoss) < 0) {
                        maxLoss = positionReturn;
                        worstPerformer = position.getAsset().getTicker();
                    }
                } else if (positionPnL.compareTo(BigDecimal.ZERO) > 0) {
                    winners++;
                    if (positionReturn.compareTo(maxGain) > 0) {
                        maxGain = positionReturn;
                        bestPerformer = position.getAsset().getTicker();
                    }
                }
            }
        }

        BigDecimal totalPnL = totalMarketValue.subtract(totalCost);
        BigDecimal totalReturn = totalCost.compareTo(BigDecimal.ZERO) > 0
            ? totalPnL.divide(totalCost, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        // Calculate win rate
        int totalPositions = winners + losers;
        BigDecimal winRate = totalPositions > 0 
            ? new BigDecimal(winners).divide(new BigDecimal(totalPositions), 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;

        // Build comprehensive portfolio context for AI
        String portfolioContext = String.format(
            "Portfolio Analysis:\n" +
            "- Total Positions: %d\n" +
            "- Winners: %d (%.1f%% win rate)\n" +
            "- Losers: %d\n" +
            "- Total Market Value: $%.2f\n" +
            "- Total Cost Basis: $%.2f\n" +
            "- Total P/L: $%.2f (%.2f%%)\n" +
            "- Best Performer: %s (+%.2f%%)\n" +
            "- Worst Performer: %s (%.2f%%)",
            totalPositions, winners, winRate, losers,
            totalMarketValue, totalCost, totalPnL, totalReturn,
            bestPerformer, maxGain, worstPerformer, maxLoss
        );

        // Generate AI insights for portfolio-level analysis
        if (positions.size() < 5) {
            generateAIAlert(AgentAssessment.AgentType.DEVILS_ADVOCATE, "PORTFOLIO", portfolioContext,
                "Analyze concentration risk and provide diversification recommendations with specific sectors or assets.",
                AgentAlert.Severity.LOW);
        } else if (positions.size() > 15) {
            generateAIAlert(AgentAssessment.AgentType.DEVILS_ADVOCATE, "PORTFOLIO", portfolioContext,
                "Analyze over-diversification and recommend position consolidation strategies.",
                AgentAlert.Severity.LOW);
        }

        if (totalReturn.compareTo(RISK_MAJOR_LOSS_THRESHOLD) < 0) {
            generateAIAlert(AgentAssessment.AgentType.BEHAVIORAL, "PORTFOLIO", portfolioContext,
                "Provide comprehensive drawdown analysis with risk management recommendations and rebalancing strategies.",
                AgentAlert.Severity.HIGH);
        } else if (totalReturn.compareTo(BigDecimal.ZERO) > 0) {
            generateAIAlert(AgentAssessment.AgentType.BEHAVIORAL, "PORTFOLIO", portfolioContext,
                "Analyze positive portfolio performance and recommend profit-taking or position management strategies.",
                AgentAlert.Severity.LOW);
        }

        if (losers > winners && totalPositions >= 3) {
            generateAIAlert(AgentAssessment.AgentType.RISK, "PORTFOLIO", portfolioContext,
                "Analyze why losing positions outnumber winners and recommend systematic improvements to strategy.",
                AgentAlert.Severity.MEDIUM);
        }
    }

    /**
     * Generate AI-powered alert using Gemini
     */
    private void generateAIAlert(AgentAssessment.AgentType agentType, String symbol, 
                                  String context, String instruction, AgentAlert.Severity severity) {
        String agentPersona = getAgentPersona(agentType);
        
        String prompt = String.format(
            "%s\n\n" +
            "%s\n\n" +
            "%s\n\n" +
            "Provide a concise, actionable insight (2-3 sentences max, under 250 characters). " +
            "Be specific with numbers and recommendations. Start with an emoji that matches the sentiment.",
            agentPersona, context, instruction
        );

        try {
            String aiInsight = geminiClient.generateText(prompt);
            
            // Clean up the response
            aiInsight = aiInsight.trim();
            if (aiInsight.length() > 300) {
                aiInsight = aiInsight.substring(0, 297) + "...";
            }
            
            if (!aiInsight.startsWith("Gemini") && !aiInsight.isBlank()) {
                createAlert(agentType, aiInsight, severity);
            }
        } catch (Exception e) {
            log.error("Error generating AI alert for {}: {}", symbol, e.getMessage());
        }
    }

    private String getAgentPersona(AgentAssessment.AgentType agentType) {
        return switch (agentType) {
            case RISK -> "You are a RISK MANAGEMENT AGENT. Focus on downside protection, stop-losses, and capital preservation.";
            case BEHAVIORAL -> "You are a BEHAVIORAL FINANCE AGENT. Analyze profit-taking opportunities and emotional trading patterns.";
            case ALPHA -> "You are an ALPHA GENERATION AGENT. Identify momentum, technical patterns, and alpha opportunities.";
            case DEVILS_ADVOCATE -> "You are a CONTRARIAN AGENT. Challenge consensus, identify mean reversion, and warn against overconfidence.";
        };
    }

    private void createAlert(AgentAssessment.AgentType agentType, String message, AgentAlert.Severity severity) {
        // Check if similar alert exists in last 5 minutes
        LocalDateTime fiveMinutesAgo = LocalDateTime.now().minusMinutes(5);
        boolean exists = agentAlertRepository.findTop100ByOrderByTimestampDesc().stream()
            .filter(alert -> alert.getTimestamp().isAfter(fiveMinutesAgo))
            .filter(alert -> alert.getAgentType() == agentType)
            .anyMatch(alert -> alert.getMessage().equals(message));

        if (!exists) {
            AgentAlert alert = AgentAlert.builder()
                .agentType(agentType)
                .message(message)
                .severity(severity)
                .build();
            agentAlertRepository.save(alert);
            log.debug("Created {} alert: {}", agentType, message);
        }
    }

    private void clearOldAlerts() {
        List<AgentAlert> allAlerts = agentAlertRepository.findAll();
        if (allAlerts.size() > 100) {
            // Keep only the newest 100
            List<AgentAlert> toDelete = allAlerts.stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .skip(100)
                .toList();
            agentAlertRepository.deleteAll(toDelete);
        }
    }

}
