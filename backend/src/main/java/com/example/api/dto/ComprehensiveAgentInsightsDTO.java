package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComprehensiveAgentInsightsDTO {
    
    private PortfolioOverview portfolioOverview;
    private RiskAnalysis riskAnalysis;
    private BehavioralAnalysis behavioralAnalysis;
    private AlphaAnalysis alphaAnalysis;
    private Contrarian contrarian;
    private List<ActionableRecommendation> recommendations;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PortfolioOverview {
        private BigDecimal totalValue;
        private BigDecimal totalPnL;
        private BigDecimal totalPnLPercentage;
        private Integer positionCount;
        private String marketSentiment;
        private String aiOverview;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskAnalysis {
        private String riskLevel; // LOW, MEDIUM, HIGH, CRITICAL
        private BigDecimal portfolioVolatility;
        private BigDecimal maxDrawdown;
        private List<String> riskFactors;
        private String aiInsight;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BehavioralAnalysis {
        private String emotionalState; // FEARFUL, CAUTIOUS, NEUTRAL, CONFIDENT, EUPHORIC
        private Integer winningPositions;
        private Integer losingPositions;
        private BigDecimal avgWinPercentage;
        private BigDecimal avgLossPercentage;
        private String aiInsight;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AlphaAnalysis {
        private List<MomentumPlay> momentumPlays;
        private List<String> technicalPatterns;
        private String marketPhase; // ACCUMULATION, MARKUP, DISTRIBUTION, DECLINE
        private String aiInsight;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MomentumPlay {
        private String ticker;
        private BigDecimal momentum;
        private String signal; // STRONG_BUY, BUY, HOLD, SELL, STRONG_SELL
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Contrarian {
        private List<String> warnings;
        private List<String> opportunities;
        private String aiInsight;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionableRecommendation {
        private String action; // BUY, SELL, HOLD, REDUCE, INCREASE
        private String ticker;
        private String reason;
        private String priority; // HIGH, MEDIUM, LOW
        private String agent; // RISK, BEHAVIORAL, ALPHA, DEVILS_ADVOCATE
    }
}
