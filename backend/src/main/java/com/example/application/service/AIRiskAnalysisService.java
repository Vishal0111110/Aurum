package com.example.application.service;

import com.example.domain.entity.Asset;
import com.example.domain.entity.Position;
import com.example.domain.repository.AssetRepository;
import com.example.domain.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI-Powered Risk Analysis Service
 * Provides comprehensive risk metrics, correlations, and intelligent insights
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AIRiskAnalysisService {

    private final PositionRepository positionRepository;
    private final AssetRepository assetRepository;
    private final EodHistoricalDataService eodHistoricalDataService;

    /**
     * Calculate comprehensive risk metrics for a position
     */
    public Map<String, Object> calculatePositionRiskMetrics(Position position, BigDecimal portfolioValue) {
        Map<String, Object> metrics = new HashMap<>();
        
        BigDecimal marketValue = position.calculateMarketValue();
        BigDecimal exposurePercent = portfolioValue.compareTo(BigDecimal.ZERO) > 0 
            ? marketValue.divide(portfolioValue, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
            : BigDecimal.ZERO;
        
        Asset asset = position.getAsset();
        
        // Calculate volatility (annualized standard deviation)
        BigDecimal volatility = calculateVolatility(asset);
        
        // Calculate beta (market correlation)
        BigDecimal beta = calculateBeta(asset);
        
        // Calculate Value at Risk (VaR) - 95% confidence, 1-day
        BigDecimal var95 = calculateVaR(marketValue, volatility, new BigDecimal("1.645"));
        
        // Calculate Conditional VaR (Expected Shortfall)
        BigDecimal cvar95 = var95.multiply(new BigDecimal("1.2"));
        
        // Calculate Sharpe Ratio (assuming risk-free rate of 4%)
        BigDecimal sharpeRatio = calculateSharpeRatio(position, volatility);
        
        // Risk level determination
        String riskLevel = determineRiskLevel(exposurePercent, volatility, beta);
        
        // Position concentration risk
        BigDecimal concentrationRisk = calculateConcentrationRisk(exposurePercent);
        
        metrics.put("exposurePercent", exposurePercent.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("marketValue", marketValue.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("unrealizedPnL", position.calculateUnrealizedPnL().setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("level", riskLevel);
        metrics.put("volatility", volatility.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("beta", beta.setScale(3, RoundingMode.HALF_UP).doubleValue());
        metrics.put("var95", var95.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("cvar95", cvar95.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("sharpeRatio", sharpeRatio.setScale(2, RoundingMode.HALF_UP).doubleValue());
        metrics.put("concentrationRisk", concentrationRisk.setScale(2, RoundingMode.HALF_UP).doubleValue());
        
        return metrics;
    }

    /**
     * Generate AI-powered insights for the portfolio risk profile
     */
    public Map<String, Object> generateRiskInsights(List<Position> positions, BigDecimal portfolioValue) {
        Map<String, Object> insights = new HashMap<>();
        
        if (positions.isEmpty()) {
            insights.put("overallRisk", "UNKNOWN");
            insights.put("riskScore", 0);
            insights.put("insights", Collections.emptyList());
            insights.put("recommendations", Collections.emptyList());
            return insights;
        }
        
        List<String> aiInsights = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        
        // Calculate portfolio-level metrics
        BigDecimal portfolioVolatility = calculatePortfolioVolatility(positions, portfolioValue);
        BigDecimal portfolioBeta = calculatePortfolioBeta(positions, portfolioValue);
        BigDecimal totalVar = calculatePortfolioVaR(positions, portfolioValue);
        BigDecimal maxDrawdown = calculateMaxDrawdown(positions);
        
        // Concentration analysis
        Map<String, BigDecimal> sectorExposure = analyzeSectorConcentration(positions, portfolioValue);
        BigDecimal maxConcentration = sectorExposure.values().stream()
            .max(Comparator.naturalOrder())
            .orElse(BigDecimal.ZERO);
        
        // Correlation analysis
        double avgCorrelation = calculateAverageCorrelation(positions);
        
        // Risk score calculation (0-100)
        int riskScore = calculateOverallRiskScore(portfolioVolatility, portfolioBeta, maxConcentration, avgCorrelation);
        
        // Generate AI insights based on analysis
        if (portfolioVolatility.compareTo(new BigDecimal("25")) > 0) {
            aiInsights.add("⚠️ Portfolio exhibits HIGH volatility (" + portfolioVolatility.setScale(1, RoundingMode.HALF_UP) + "%). " +
                          "Consider rebalancing towards lower-volatility assets.");
        } else if (portfolioVolatility.compareTo(new BigDecimal("15")) > 0) {
            aiInsights.add("Portfolio shows MODERATE volatility (" + portfolioVolatility.setScale(1, RoundingMode.HALF_UP) + "%). " +
                          "Within acceptable range for growth-oriented strategy.");
        } else {
            aiInsights.add("✓ Portfolio maintains LOW volatility (" + portfolioVolatility.setScale(1, RoundingMode.HALF_UP) + "%). " +
                          "Stable risk profile detected.");
        }
        
        if (portfolioBeta.compareTo(new BigDecimal("1.3")) > 0) {
            aiInsights.add("⚠️ Portfolio beta is " + portfolioBeta.setScale(2, RoundingMode.HALF_UP) + 
                          ", indicating HIGH market sensitivity. Portfolio will amplify market movements.");
            recommendations.add("Consider adding low-beta or defensive stocks to reduce market correlation");
        } else if (portfolioBeta.compareTo(new BigDecimal("0.7")) < 0) {
            aiInsights.add("Portfolio beta is " + portfolioBeta.setScale(2, RoundingMode.HALF_UP) + 
                          ", showing LOW market correlation. Portfolio is relatively market-independent.");
        }
        
        if (maxConcentration.compareTo(new BigDecimal("30")) > 0) {
            aiInsights.add("⚠️ CRITICAL: Single position concentration at " + maxConcentration.setScale(1, RoundingMode.HALF_UP) + 
                          "%. Excessive concentration increases unsystematic risk.");
            recommendations.add("URGENT: Reduce largest position to below 25% through partial liquidation");
            recommendations.add("Diversify into uncorrelated sectors to spread risk");
        } else if (maxConcentration.compareTo(new BigDecimal("20")) > 0) {
            aiInsights.add("⚠️ Significant concentration detected (" + maxConcentration.setScale(1, RoundingMode.HALF_UP) + 
                          "%). Monitor closely for concentration risk.");
            recommendations.add("Consider gradual position sizing reduction");
        }
        
        if (avgCorrelation > 0.7) {
            aiInsights.add("⚠️ HIGH average correlation (" + String.format("%.2f", avgCorrelation) + 
                          ") between positions. Portfolio lacks true diversification.");
            recommendations.add("Add positions in uncorrelated or negatively correlated assets");
            recommendations.add("Consider different sectors or asset classes (commodities, bonds, etc.)");
        } else if (avgCorrelation > 0.5) {
            aiInsights.add("Moderate correlation detected (" + String.format("%.2f", avgCorrelation) + 
                          "). Portfolio has reasonable diversification.");
        } else {
            aiInsights.add("✓ LOW correlation (" + String.format("%.2f", avgCorrelation) + 
                          ") indicates strong diversification across positions.");
        }
        
        // VaR analysis
        BigDecimal varPercentage = totalVar.divide(portfolioValue, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
        if (varPercentage.compareTo(new BigDecimal("5")) > 0) {
            aiInsights.add("⚠️ Daily VaR at " + varPercentage.setScale(1, RoundingMode.HALF_UP) + 
                          "% indicates elevated downside risk. Portfolio could lose $" + 
                          totalVar.setScale(0, RoundingMode.HALF_UP) + " in 1 day (95% confidence).");
            recommendations.add("Consider hedging strategies (protective puts, inverse ETFs)");
        } else {
            aiInsights.add("Daily VaR: $" + totalVar.setScale(0, RoundingMode.HALF_UP) + 
                          " (" + varPercentage.setScale(1, RoundingMode.HALF_UP) + "%). Risk exposure is manageable.");
        }
        
        // Max drawdown analysis
        if (maxDrawdown.compareTo(new BigDecimal("15")) > 0) {
            aiInsights.add("⚠️ Historical max drawdown of " + maxDrawdown.setScale(1, RoundingMode.HALF_UP) + 
                          "% detected. Portfolio has experienced significant losses.");
            recommendations.add("Implement stop-loss strategies to limit future drawdowns");
        }
        
        // Sharpe ratio analysis
        BigDecimal avgSharpe = calculatePortfolioSharpe(positions, portfolioValue, portfolioVolatility);
        if (avgSharpe.compareTo(new BigDecimal("1.5")) > 0) {
            aiInsights.add("✓ EXCELLENT risk-adjusted returns. Portfolio Sharpe Ratio: " + 
                          avgSharpe.setScale(2, RoundingMode.HALF_UP));
        } else if (avgSharpe.compareTo(new BigDecimal("0.5")) < 0) {
            aiInsights.add("⚠️ LOW risk-adjusted returns. Portfolio Sharpe Ratio: " + 
                          avgSharpe.setScale(2, RoundingMode.HALF_UP) + ". Returns don't justify risk taken.");
            recommendations.add("Re-evaluate position selection - seek higher quality assets");
        }
        
        // Determine overall risk level
        String overallRisk;
        if (riskScore >= 70) {
            overallRisk = "HIGH";
            recommendations.add("IMMEDIATE ACTION REQUIRED: Portfolio risk is elevated");
            recommendations.add("Review and reduce exposure to highest-risk positions");
        } else if (riskScore >= 50) {
            overallRisk = "MODERATE";
        } else {
            overallRisk = "LOW";
        }
        
        insights.put("overallRisk", overallRisk);
        insights.put("riskScore", riskScore);
        insights.put("portfolioVolatility", portfolioVolatility.setScale(2, RoundingMode.HALF_UP).doubleValue());
        insights.put("portfolioBeta", portfolioBeta.setScale(3, RoundingMode.HALF_UP).doubleValue());
        insights.put("portfolioVaR", totalVar.setScale(2, RoundingMode.HALF_UP).doubleValue());
        insights.put("avgCorrelation", Math.round(avgCorrelation * 100.0) / 100.0);
        insights.put("maxConcentration", maxConcentration.setScale(2, RoundingMode.HALF_UP).doubleValue());
        insights.put("sharpeRatio", avgSharpe.setScale(2, RoundingMode.HALF_UP).doubleValue());
        insights.put("maxDrawdown", maxDrawdown.setScale(2, RoundingMode.HALF_UP).doubleValue());
        insights.put("insights", aiInsights);
        insights.put("recommendations", recommendations);
        insights.put("analyzedAt", LocalDateTime.now());
        
        return insights;
    }

    // Private calculation methods

    private BigDecimal calculateHistoricalVolatility(String ticker) {
        List<BigDecimal> closes = eodHistoricalDataService.fetchDefaultDailyCloses(ticker);
        List<Double> returns = computeDailyReturns(closes);
        if (returns.size() < 2) {
            return null;
        }

        double stdDev = standardDeviation(returns);
        double annualizedVolatility = stdDev * Math.sqrt(252) * 100.0;
        return BigDecimal.valueOf(annualizedVolatility);
    }

    private BigDecimal calculateHistoricalBeta(String ticker) {
        List<BigDecimal> assetCloses = eodHistoricalDataService.fetchDefaultDailyCloses(ticker);
        List<BigDecimal> benchmarkCloses = eodHistoricalDataService.fetchDefaultDailyCloses("SPY.US");

        List<Double> assetReturns = computeDailyReturns(assetCloses);
        List<Double> benchmarkReturns = computeDailyReturns(benchmarkCloses);
        int n = Math.min(assetReturns.size(), benchmarkReturns.size());
        if (n < 2) {
            return null;
        }

        List<Double> alignedAsset = assetReturns.subList(assetReturns.size() - n, assetReturns.size());
        List<Double> alignedBenchmark = benchmarkReturns.subList(benchmarkReturns.size() - n, benchmarkReturns.size());

        double meanAsset = alignedAsset.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanBenchmark = alignedBenchmark.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        double covariance = 0.0;
        double variance = 0.0;
        for (int i = 0; i < n; i++) {
            double a = alignedAsset.get(i) - meanAsset;
            double b = alignedBenchmark.get(i) - meanBenchmark;
            covariance += a * b;
            variance += b * b;
        }

        if (variance == 0.0) {
            return null;
        }

        double beta = covariance / variance;
        return BigDecimal.valueOf(beta);
    }

    private BigDecimal calculateHistoricalMaxDrawdown(String ticker) {
        List<BigDecimal> closes = eodHistoricalDataService.fetchDefaultDailyCloses(ticker);
        if (closes.size() < 2) {
            return null;
        }

        BigDecimal peak = closes.get(0);
        BigDecimal maxDrawdown = BigDecimal.ZERO;

        for (BigDecimal close : closes) {
            if (close.compareTo(peak) > 0) {
                peak = close;
            } else if (peak.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal drawdown = close.subtract(peak)
                    .divide(peak, 6, RoundingMode.HALF_UP);
                if (drawdown.compareTo(maxDrawdown) < 0) {
                    maxDrawdown = drawdown;
                }
            }
        }

        return maxDrawdown.abs().multiply(new BigDecimal("100"));
    }

    private List<Double> computeDailyReturns(List<BigDecimal> closes) {
        if (closes == null || closes.size() < 2) {
            return List.of();
        }

        List<Double> returns = new ArrayList<>();
        for (int i = 1; i < closes.size(); i++) {
            BigDecimal previous = closes.get(i - 1);
            BigDecimal current = closes.get(i);
            if (previous.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            double r = current.subtract(previous)
                .divide(previous, 8, RoundingMode.HALF_UP)
                .doubleValue();
            returns.add(r);
        }
        return returns;
    }

    private double standardDeviation(List<Double> values) {
        if (values.size() < 2) {
            return 0.0;
        }

        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double variance = 0.0;
        for (double value : values) {
            double diff = value - mean;
            variance += diff * diff;
        }
        variance /= (values.size() - 1);
        return Math.sqrt(variance);
    }
    
    private BigDecimal calculateVolatility(Asset asset) {
        BigDecimal historicalVolatility = calculateHistoricalVolatility(asset.getTicker());
        if (historicalVolatility != null) {
            return historicalVolatility;
        }

        String assetType = asset.getAssetType() != null ? asset.getAssetType().toString() : "STOCK";

        Map<String, BigDecimal> typeVolatility = Map.of(
            "STOCK", new BigDecimal("25.0"),
            "BOND", new BigDecimal("12.0"),
            "ETF", new BigDecimal("18.0"),
            "CASH", new BigDecimal("0.1")
        );

        return typeVolatility.getOrDefault(assetType, new BigDecimal("24.0"));
    }

    private BigDecimal calculateBeta(Asset asset) {
        BigDecimal historicalBeta = calculateHistoricalBeta(asset.getTicker());
        if (historicalBeta != null) {
            return historicalBeta;
        }

        String assetType = asset.getAssetType() != null ? asset.getAssetType().toString() : "STOCK";

        Map<String, BigDecimal> typeBeta = Map.of(
            "STOCK", new BigDecimal("1.15"),
            "BOND", new BigDecimal("0.35"),
            "ETF", new BigDecimal("0.95"),
            "CASH", new BigDecimal("0.0")
        );

        return typeBeta.getOrDefault(assetType, new BigDecimal("1.00"));
    }

    private BigDecimal calculateVaR(BigDecimal marketValue, BigDecimal volatility, BigDecimal zScore) {
        // VaR = Value × Volatility × Z-score × sqrt(1 day)
        // For daily: sqrt(1/252) ≈ 0.063
        BigDecimal dailyVol = volatility.multiply(new BigDecimal("0.063"));
        return marketValue.multiply(dailyVol).multiply(zScore).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateSharpeRatio(Position position, BigDecimal volatility) {
        // Sharpe = (Return - RiskFreeRate) / Volatility
        // Assuming 4% risk-free rate
        BigDecimal totalCost = position.calculateTotalCost();
        if (totalCost.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal totalReturn = position.calculateUnrealizedPnL()
            .divide(totalCost, 4, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("100"));
        
        BigDecimal excessReturn = totalReturn.subtract(new BigDecimal("4"));
        
        if (volatility.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        return excessReturn.divide(volatility, 4, RoundingMode.HALF_UP);
    }

    private String determineRiskLevel(BigDecimal exposure, BigDecimal volatility, BigDecimal beta) {
        int riskPoints = 0;
        
        // Exposure contribution
        if (exposure.compareTo(new BigDecimal("25")) > 0) riskPoints += 3;
        else if (exposure.compareTo(new BigDecimal("15")) > 0) riskPoints += 2;
        else if (exposure.compareTo(new BigDecimal("8")) > 0) riskPoints += 1;
        
        // Volatility contribution
        if (volatility.compareTo(new BigDecimal("30")) > 0) riskPoints += 3;
        else if (volatility.compareTo(new BigDecimal("20")) > 0) riskPoints += 2;
        else if (volatility.compareTo(new BigDecimal("15")) > 0) riskPoints += 1;
        
        // Beta contribution
        if (beta.compareTo(new BigDecimal("1.3")) > 0) riskPoints += 2;
        else if (beta.compareTo(new BigDecimal("1.1")) > 0) riskPoints += 1;
        
        if (riskPoints >= 6) return "HIGH";
        if (riskPoints >= 3) return "MEDIUM";
        return "LOW";
    }

    private BigDecimal calculateConcentrationRisk(BigDecimal exposurePercent) {
        // Higher exposure = higher concentration risk
        if (exposurePercent.compareTo(new BigDecimal("30")) > 0) {
            return new BigDecimal("95");
        } else if (exposurePercent.compareTo(new BigDecimal("20")) > 0) {
            return new BigDecimal("75");
        } else if (exposurePercent.compareTo(new BigDecimal("10")) > 0) {
            return new BigDecimal("50");
        } else {
            return new BigDecimal("25");
        }
    }

    private BigDecimal calculatePortfolioVolatility(List<Position> positions, BigDecimal portfolioValue) {
        if (positions.isEmpty()) return BigDecimal.ZERO;
        
        BigDecimal weightedVolatility = BigDecimal.ZERO;
        
        for (Position position : positions) {
            BigDecimal marketValue = position.calculateMarketValue();
            BigDecimal weight = marketValue.divide(portfolioValue, 4, RoundingMode.HALF_UP);
            BigDecimal volatility = calculateVolatility(position.getAsset());
            
            weightedVolatility = weightedVolatility.add(weight.multiply(volatility));
        }
        
        // Adjust for diversification (reduce by correlation factor)
        double avgCorr = calculateAverageCorrelation(positions);
        BigDecimal diversificationFactor = new BigDecimal(String.valueOf(0.7 + (0.3 * avgCorr)));
        
        return weightedVolatility.multiply(diversificationFactor);
    }

    private BigDecimal calculatePortfolioBeta(List<Position> positions, BigDecimal portfolioValue) {
        if (positions.isEmpty()) return BigDecimal.ONE;
        
        BigDecimal weightedBeta = BigDecimal.ZERO;
        
        for (Position position : positions) {
            BigDecimal marketValue = position.calculateMarketValue();
            BigDecimal weight = marketValue.divide(portfolioValue, 4, RoundingMode.HALF_UP);
            BigDecimal beta = calculateBeta(position.getAsset());
            
            weightedBeta = weightedBeta.add(weight.multiply(beta));
        }
        
        return weightedBeta;
    }

    private BigDecimal calculatePortfolioVaR(List<Position> positions, BigDecimal portfolioValue) {
        BigDecimal volatility = calculatePortfolioVolatility(positions, portfolioValue);
        return calculateVaR(portfolioValue, volatility, new BigDecimal("1.645"));
    }

    private BigDecimal calculateMaxDrawdown(List<Position> positions) {
        if (positions.isEmpty()) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalValue = positions.stream()
            .map(Position::calculateMarketValue)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalValue.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal weightedDrawdown = BigDecimal.ZERO;
            int drawdownCount = 0;

            for (Position position : positions) {
                BigDecimal drawdown = calculateHistoricalMaxDrawdown(position.getAsset().getTicker());
                if (drawdown != null) {
                    BigDecimal weight = position.calculateMarketValue()
                        .divide(totalValue, 6, RoundingMode.HALF_UP);
                    weightedDrawdown = weightedDrawdown.add(drawdown.multiply(weight));
                    drawdownCount++;
                }
            }

            if (drawdownCount > 0) {
                return weightedDrawdown.setScale(2, RoundingMode.HALF_UP);
            }
        }

        // Fallback: use average of negative P&L positions
        BigDecimal totalNegativePnL = BigDecimal.ZERO;
        int negativeCount = 0;

        for (Position position : positions) {
            BigDecimal pnl = position.calculateUnrealizedPnL();
            if (pnl.compareTo(BigDecimal.ZERO) < 0) {
                totalNegativePnL = totalNegativePnL.add(pnl.abs());
                negativeCount++;
            }
        }

        if (negativeCount == 0) return BigDecimal.ZERO;

        return totalNegativePnL.divide(new BigDecimal(negativeCount), 2, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("0.1"));
    }

    private Map<String, BigDecimal> analyzeSectorConcentration(List<Position> positions, BigDecimal portfolioValue) {
        Map<String, BigDecimal> typeExposure = new HashMap<>();
        
        for (Position position : positions) {
            String assetType = position.getAsset().getAssetType() != null ? 
                position.getAsset().getAssetType().toString() : "STOCK";
            BigDecimal marketValue = position.calculateMarketValue();
            BigDecimal exposure = marketValue.divide(portfolioValue, 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
            
            typeExposure.merge(assetType, exposure, BigDecimal::add);
        }
        
        return typeExposure;
    }

    private double calculateAverageCorrelation(List<Position> positions) {
        // Simplified correlation based on asset type overlap
        if (positions.size() < 2) return 0.0;
        
        Map<String, Long> typeCounts = positions.stream()
            .collect(Collectors.groupingBy(
                p -> p.getAsset().getAssetType() != null ? p.getAsset().getAssetType().toString() : "STOCK",
                Collectors.counting()
            ));
        
        long maxTypeCount = typeCounts.values().stream()
            .max(Comparator.naturalOrder())
            .orElse(1L);
        
        // Higher type concentration = higher correlation
        return (double) maxTypeCount / positions.size();
    }

    private int calculateOverallRiskScore(BigDecimal volatility, BigDecimal beta, 
                                         BigDecimal concentration, double correlation) {
        int score = 0;
        
        // Volatility contribution (0-30 points)
        if (volatility.compareTo(new BigDecimal("30")) > 0) score += 30;
        else if (volatility.compareTo(new BigDecimal("25")) > 0) score += 25;
        else if (volatility.compareTo(new BigDecimal("20")) > 0) score += 20;
        else if (volatility.compareTo(new BigDecimal("15")) > 0) score += 10;
        else score += 5;
        
        // Beta contribution (0-25 points)
        if (beta.compareTo(new BigDecimal("1.4")) > 0) score += 25;
        else if (beta.compareTo(new BigDecimal("1.2")) > 0) score += 20;
        else if (beta.compareTo(new BigDecimal("1.0")) > 0) score += 10;
        else score += 5;
        
        // Concentration contribution (0-30 points)
        if (concentration.compareTo(new BigDecimal("30")) > 0) score += 30;
        else if (concentration.compareTo(new BigDecimal("25")) > 0) score += 25;
        else if (concentration.compareTo(new BigDecimal("20")) > 0) score += 20;
        else if (concentration.compareTo(new BigDecimal("15")) > 0) score += 10;
        else score += 5;
        
        // Correlation contribution (0-15 points)
        if (correlation > 0.8) score += 15;
        else if (correlation > 0.6) score += 10;
        else if (correlation > 0.4) score += 5;
        
        return Math.min(score, 100);
    }

    private BigDecimal calculatePortfolioSharpe(List<Position> positions, BigDecimal portfolioValue, 
                                                BigDecimal portfolioVol) {
        if (positions.isEmpty() || portfolioVol.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal totalPnL = positions.stream()
            .map(Position::calculateUnrealizedPnL)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        BigDecimal portfolioReturn = totalPnL.divide(portfolioValue, 4, RoundingMode.HALF_UP)
            .multiply(new BigDecimal("100"));
        
        BigDecimal excessReturn = portfolioReturn.subtract(new BigDecimal("4"));
        
        return excessReturn.divide(portfolioVol, 4, RoundingMode.HALF_UP);
    }
}
