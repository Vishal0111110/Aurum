package com.example.application.service;

import com.example.api.dto.*;
import com.example.domain.entity.*;
import com.example.domain.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BehaviorService {

    private final BehaviorPatternRepository behaviorPatternRepository;
    private final BehaviorMetricRepository behaviorMetricRepository;
    private final AgentDisagreementRepository agentDisagreementRepository;
    private final TransactionRepository transactionRepository;
    private final PortfolioRepository portfolioRepository;

    @Transactional(readOnly = true)
    public List<BehaviorPatternDTO> listPatterns() {
        return behaviorPatternRepository.findAll().stream()
            .map(this::mapPattern)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public BehaviorSummaryDTO getSummary(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();

        Long portfolioId = portfolioRepository.findPrimaryPortfolio()
            .map(Portfolio::getId)
            .orElse(null);

        if (portfolioId == null) {
            return emptySummary(startDate, endDate);
        }

        List<TradeOutcome> outcomes = buildTradeOutcomes(portfolioId, start, end);

        long wins = outcomes.stream().filter(TradeOutcome::win).count();
        long losses = outcomes.size() - wins;
        long decided = outcomes.size();

        BigDecimal winRate = decided == 0
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(wins * 100.0 / decided).setScale(2, RoundingMode.HALF_UP);

        List<BigDecimal> holdDays = outcomes.stream()
            .map(TradeOutcome::daysHeld)
            .collect(Collectors.toList());
        List<BigDecimal> returnPercents = outcomes.stream()
            .map(TradeOutcome::returnPercent)
            .collect(Collectors.toList());
        List<BigDecimal> drawdowns = outcomes.stream()
            .map(outcome -> outcome.returnPercent().compareTo(BigDecimal.ZERO) < 0
                ? outcome.returnPercent().abs()
                : BigDecimal.ZERO)
            .collect(Collectors.toList());

        BigDecimal avgHoldDays = average(holdDays);
        BigDecimal avgReturnPercent = average(returnPercents);
        BigDecimal medianReturnPercent = median(returnPercents);
        BigDecimal returnVolatility = standardDeviation(returnPercents);
        BigDecimal riskAdjustedReturn = returnVolatility.compareTo(BigDecimal.ZERO) == 0
            ? BigDecimal.ZERO
            : avgReturnPercent.divide(returnVolatility, 4, RoundingMode.HALF_UP);
        BigDecimal avgDrawdownPercent = average(drawdowns);

        TimingInsight timingInsight = buildTimingInsight(outcomes);
        List<BehaviorPatternDTO> patterns = buildBehaviorPatterns(outcomes);

        List<BehaviorMetricDTO> metrics = buildSummaryMetrics(
            winRate,
            avgHoldDays,
            avgReturnPercent,
            avgDrawdownPercent,
            medianReturnPercent,
            returnVolatility,
            riskAdjustedReturn,
            outcomes.size(),
            (int) decided
        );

        List<AgentReliabilityDTO> reliability = buildAgentReliability();

        return BehaviorSummaryDTO.builder()
            .startDate(startDate)
            .endDate(endDate)
            .lastUpdated(LocalDateTime.now())
            .demo(false)
            .totalDecisions(outcomes.size())
            .closedDecisions((int) decided)
            .winRate(winRate)
            .avgHoldDays(avgHoldDays)
            .avgReturnPercent(avgReturnPercent)
            .medianReturnPercent(medianReturnPercent)
            .returnVolatility(returnVolatility)
            .riskAdjustedReturn(riskAdjustedReturn)
            .avgDrawdownPercent(avgDrawdownPercent)
            .bestHour(timingInsight.bestHour())
            .worstHour(timingInsight.worstHour())
            .patterns(patterns)
            .metrics(metrics)
            .agentReliability(reliability)
            .build();
    }

    @Transactional(readOnly = true)
    public BehaviorHeatmapDTO getHeatmap(LocalDate startDate, LocalDate endDate) {
        List<TimeBucket> buckets = buildTimeBuckets(startDate, endDate);
        List<String> periods = buckets.stream().map(TimeBucket::label).collect(Collectors.toList());

        Long portfolioId = portfolioRepository.findPrimaryPortfolio()
            .map(Portfolio::getId)
            .orElse(null);
        if (portfolioId == null) {
            return emptyHeatmap(startDate, endDate, periods);
        }

        LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
        LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
        List<TradeOutcome> outcomes = buildTradeOutcomes(portfolioId, start, end);

        Map<String, List<BigDecimal>> biasSeries = new HashMap<>();
        for (TimeBucket bucket : buckets) {
            List<TradeOutcome> bucketOutcomes = outcomes.stream()
                .filter(outcome -> isInRange(outcome.exitTime(), bucket.start(), bucket.end()))
                .collect(Collectors.toList());
            List<BehaviorPatternDTO> bucketPatterns = buildBehaviorPatterns(bucketOutcomes);
            for (BehaviorPatternDTO pattern : bucketPatterns) {
                biasSeries.computeIfAbsent(pattern.getBiasType(), key -> new ArrayList<>());
                biasSeries.get(pattern.getBiasType()).add(pattern.getConfidence());
            }
        }

        List<BehaviorHeatmapRowDTO> rows = biasSeries.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> BehaviorHeatmapRowDTO.builder()
                .bias(entry.getKey())
                .values(padSeries(entry.getValue(), buckets.size()))
                .build())
            .collect(Collectors.toList());

        return BehaviorHeatmapDTO.builder()
            .startDate(startDate)
            .endDate(endDate)
            .demo(false)
            .periods(periods)
            .rows(rows)
            .build();
    }


    @Transactional
    public BehaviorPatternDTO createPattern(BehaviorPatternDTO request) {
        BehaviorPattern pattern = BehaviorPattern.builder()
            .name(request.getName())
            .confidence(request.getConfidence())
            .validationStatus(request.getValidationStatus())
            .build();
        return mapPattern(behaviorPatternRepository.save(pattern));
    }

    @Transactional(readOnly = true)
    public List<BehaviorMetricDTO> listMetrics() {
        return behaviorMetricRepository.findAll().stream()
            .map(this::mapMetric)
            .collect(Collectors.toList());
    }

    @Transactional
    public BehaviorMetricDTO createMetric(BehaviorMetricDTO request) {
        BehaviorMetric metric = BehaviorMetric.builder()
            .metricName(request.getMetricName())
            .metricValue(request.getMetricValue())
            .build();
        return mapMetric(behaviorMetricRepository.save(metric));
    }

    @Transactional(readOnly = true)
    public List<AgentDisagreementDTO> listDisagreements() {
        return agentDisagreementRepository.findAll().stream()
            .map(this::mapDisagreement)
            .collect(Collectors.toList());
    }

    @Transactional
    public AgentDisagreementDTO createDisagreement(AgentDisagreementDTO request) {
        AgentDisagreement disagreement = AgentDisagreement.builder()
            .agent(request.getAgent())
            .decision(request.getDecision())
            .outcome(request.getOutcome())
            .build();
        return mapDisagreement(agentDisagreementRepository.save(disagreement));
    }

    private BehaviorPatternDTO mapPattern(BehaviorPattern pattern) {
        return BehaviorPatternDTO.builder()
            .id(pattern.getId())
            .name(pattern.getName())
            .biasType("Custom")
            .confidence(pattern.getConfidence())
            .validationStatus(pattern.getValidationStatus())
            .impactScore(BigDecimal.ZERO)
            .sampleSize(0)
            .evidenceSummary("Manual entry")
            .firstDetectedAt(pattern.getFirstDetectedAt())
            .build();
    }

    private BehaviorMetricDTO mapMetric(BehaviorMetric metric) {
        return BehaviorMetricDTO.builder()
            .id(metric.getId())
            .metricName(metric.getMetricName())
            .metricKey(metric.getMetricName())
            .metricValue(metric.getMetricValue())
            .metricUnit("value")
            .recordedAt(metric.getRecordedAt())
            .build();
    }

    private AgentDisagreementDTO mapDisagreement(AgentDisagreement disagreement) {
        return AgentDisagreementDTO.builder()
            .id(disagreement.getId())
            .agent(disagreement.getAgent())
            .decision(disagreement.getDecision())
            .outcome(disagreement.getOutcome())
            .recordedAt(disagreement.getRecordedAt())
            .build();
    }

    private boolean isInRange(LocalDateTime value, LocalDateTime start, LocalDateTime end) {
        if (value == null) return false;
        if (start != null && value.isBefore(start)) return false;
        if (end != null && !value.isBefore(end)) return false;
        return true;
    }

    private BehaviorSummaryDTO emptySummary(LocalDate startDate, LocalDate endDate) {
        return BehaviorSummaryDTO.builder()
            .startDate(startDate)
            .endDate(endDate)
            .lastUpdated(LocalDateTime.now())
            .demo(false)
            .totalDecisions(0)
            .closedDecisions(0)
            .winRate(BigDecimal.ZERO)
            .avgHoldDays(BigDecimal.ZERO)
            .avgReturnPercent(BigDecimal.ZERO)
            .medianReturnPercent(BigDecimal.ZERO)
            .returnVolatility(BigDecimal.ZERO)
            .riskAdjustedReturn(BigDecimal.ZERO)
            .avgDrawdownPercent(BigDecimal.ZERO)
            .bestHour(null)
            .worstHour(null)
            .patterns(new ArrayList<>())
            .metrics(new ArrayList<>())
            .agentReliability(new ArrayList<>())
            .build();
    }

    private BehaviorHeatmapDTO emptyHeatmap(LocalDate startDate, LocalDate endDate, List<String> periods) {
        return BehaviorHeatmapDTO.builder()
            .startDate(startDate)
            .endDate(endDate)
            .demo(false)
            .periods(periods)
            .rows(new ArrayList<>())
            .build();
    }

    private List<TradeOutcome> buildTradeOutcomes(Long portfolioId, LocalDateTime start, LocalDateTime end) {
        List<Transaction> transactions = transactionRepository.findAllByPortfolioId(portfolioId).stream()
            .sorted(Comparator.comparing(Transaction::getExecutedAt))
            .collect(Collectors.toList());

        Map<String, Deque<TradeLot>> lotsByTicker = new HashMap<>();
        List<TradeOutcome> outcomes = new ArrayList<>();

        for (Transaction transaction : transactions) {
            if (transaction.getExecutedAt() == null) continue;
            if (end != null && !transaction.getExecutedAt().isBefore(end)) {
                break;
            }

            String ticker = transaction.getAsset().getTicker();
            lotsByTicker.putIfAbsent(ticker, new ArrayDeque<>());

            if (transaction.isBuy()) {
                lotsByTicker.get(ticker).addLast(new TradeLot(
                    transaction.getQuantity().abs(),
                    transaction.getPrice(),
                    transaction.getExecutedAt()
                ));
                continue;
            }

            if (!transaction.isSell()) {
                continue;
            }

            BigDecimal remaining = transaction.getQuantity().abs();
            Deque<TradeLot> lots = lotsByTicker.get(ticker);

            while (remaining.compareTo(BigDecimal.ZERO) > 0 && !lots.isEmpty()) {
                TradeLot lot = lots.peekFirst();
                BigDecimal matchQty = remaining.min(lot.quantity());
                remaining = remaining.subtract(matchQty);

                BigDecimal buyPrice = lot.price();
                BigDecimal sellPrice = transaction.getPrice();
                if (buyPrice.compareTo(BigDecimal.ZERO) == 0) {
                    continue;
                }

                BigDecimal returnPercent = sellPrice.subtract(buyPrice)
                    .divide(buyPrice, 6, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100));

                BigDecimal daysHeld = daysBetween(lot.executedAt(), transaction.getExecutedAt());
                BigDecimal notional = matchQty.multiply(buyPrice);

                if (isInRange(transaction.getExecutedAt(), start, end)) {
                    outcomes.add(new TradeOutcome(
                        ticker,
                        lot.executedAt(),
                        transaction.getExecutedAt(),
                        returnPercent,
                        daysHeld,
                        notional
                    ));
                }

                if (matchQty.compareTo(lot.quantity()) >= 0) {
                    lots.pollFirst();
                } else {
                    lots.pollFirst();
                    lots.addFirst(new TradeLot(lot.quantity().subtract(matchQty), lot.price(), lot.executedAt()));
                }
            }
        }

        return outcomes;
    }

    private BigDecimal daysBetween(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) return BigDecimal.ZERO;
        long hours = Duration.between(start, end).toHours();
        return BigDecimal.valueOf(hours).divide(BigDecimal.valueOf(24), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal average(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) return BigDecimal.ZERO;
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal median(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) return BigDecimal.ZERO;
        List<BigDecimal> sorted = values.stream().sorted().collect(Collectors.toList());
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) return sorted.get(middle);
        return sorted.get(middle - 1).add(sorted.get(middle)).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal standardDeviation(List<BigDecimal> values) {
        if (values == null || values.size() < 2) return BigDecimal.ZERO;
        BigDecimal avg = average(values);
        BigDecimal variance = values.stream()
            .map(value -> value.subtract(avg))
            .map(value -> value.multiply(value))
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
        return sqrt(variance);
    }

    private BigDecimal sqrt(BigDecimal value) {
        double sqrt = Math.sqrt(value.doubleValue());
        return BigDecimal.valueOf(sqrt).setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal correlation(List<BigDecimal> xs, List<BigDecimal> ys) {
        if (xs.size() != ys.size() || xs.size() < 2) return BigDecimal.ZERO;
        BigDecimal meanX = average(xs);
        BigDecimal meanY = average(ys);

        BigDecimal numerator = BigDecimal.ZERO;
        BigDecimal sumSqX = BigDecimal.ZERO;
        BigDecimal sumSqY = BigDecimal.ZERO;

        for (int i = 0; i < xs.size(); i++) {
            BigDecimal dx = xs.get(i).subtract(meanX);
            BigDecimal dy = ys.get(i).subtract(meanY);
            numerator = numerator.add(dx.multiply(dy));
            sumSqX = sumSqX.add(dx.multiply(dx));
            sumSqY = sumSqY.add(dy.multiply(dy));
        }

        BigDecimal denominator = sqrt(sumSqX).multiply(sqrt(sumSqY));
        if (denominator.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return numerator.divide(denominator, 4, RoundingMode.HALF_UP);
    }

    private BigDecimal winRate(List<TradeOutcome> outcomes) {
        long wins = outcomes.stream().filter(TradeOutcome::win).count();
        long losses = outcomes.size() - wins;
        long decided = wins + losses;
        if (decided == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(wins * 100.0 / decided).setScale(2, RoundingMode.HALF_UP);
    }

    private TimingInsight buildTimingInsight(List<TradeOutcome> outcomes) {
        if (outcomes == null || outcomes.isEmpty()) {
            return new TimingInsight(null, null);
        }

        Map<Integer, List<TradeOutcome>> byHour = outcomes.stream()
            .filter(outcome -> outcome.exitTime() != null)
            .collect(Collectors.groupingBy(outcome -> outcome.exitTime().getHour()));

        Map<Integer, BigDecimal> winRates = new HashMap<>();
        byHour.forEach((hour, hourOutcomes) -> winRates.put(hour, winRate(hourOutcomes)));

        Integer bestHour = winRates.entrySet().stream()
            .max(Comparator.comparing(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse(null);
        Integer worstHour = winRates.entrySet().stream()
            .min(Comparator.comparing(Map.Entry::getValue))
            .map(Map.Entry::getKey)
            .orElse(null);

        return new TimingInsight(bestHour, worstHour);
    }

    private List<BehaviorPatternDTO> buildBehaviorPatterns(List<TradeOutcome> outcomes) {
        List<PatternInsight> insights = Arrays.asList(
            detectDispositionEffect(outcomes),
            detectLossAversion(outcomes),
            detectAggressiveSizing(outcomes),
            detectRecencyBias(outcomes),
            detectConfirmationBias(outcomes),
            detectConcentrationBias(outcomes),
            detectOvertrading(outcomes)
        );

        return insights.stream()
            .filter(Objects::nonNull)
            .map(insight -> BehaviorPatternDTO.builder()
                .name(insight.name())
                .biasType(insight.biasType())
                .confidence(insight.confidence())
                .validationStatus(insight.status())
                .impactScore(insight.impact())
                .sampleSize(insight.sampleSize())
                .evidenceSummary(insight.evidence())
                .firstDetectedAt(LocalDateTime.now())
                .build())
            .collect(Collectors.toList());
    }

    private PatternInsight detectDispositionEffect(List<TradeOutcome> outcomes) {
        List<TradeOutcome> winners = outcomes.stream().filter(TradeOutcome::win).collect(Collectors.toList());
        List<TradeOutcome> losers = outcomes.stream().filter(outcome -> !outcome.win()).collect(Collectors.toList());
        if (winners.size() < 5 || losers.size() < 5) return null;

        BigDecimal avgHoldWinners = average(winners.stream().map(TradeOutcome::daysHeld).collect(Collectors.toList()));
        BigDecimal avgHoldLosers = average(losers.stream().map(TradeOutcome::daysHeld).collect(Collectors.toList()));
        BigDecimal avgWinReturn = average(winners.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList()));
        BigDecimal avgLossReturn = average(losers.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList())).abs();

        boolean pattern = avgHoldWinners.compareTo(avgHoldLosers) < 0 && avgWinReturn.compareTo(avgLossReturn) < 0;
        if (!pattern) return null;

        BigDecimal effectSize = avgHoldLosers.subtract(avgHoldWinners)
            .divide(avgHoldLosers.max(BigDecimal.ONE), 4, RoundingMode.HALF_UP)
            .abs();
        BigDecimal confidence = confidenceFromEffect(effectSize, winners.size() + losers.size());

        return new PatternInsight(
            "Disposition Effect",
            "Disposition",
            confidence,
            statusFromConfidence(confidence, winners.size() + losers.size()),
            effectSize.multiply(BigDecimal.valueOf(100)),
            winners.size() + losers.size(),
            "Winners held shorter than losers with weaker return capture"
        );
    }

    private PatternInsight detectLossAversion(List<TradeOutcome> outcomes) {
        List<TradeOutcome> winners = outcomes.stream().filter(TradeOutcome::win).collect(Collectors.toList());
        List<TradeOutcome> losers = outcomes.stream().filter(outcome -> !outcome.win()).collect(Collectors.toList());
        if (winners.size() < 4 || losers.size() < 4) return null;

        BigDecimal avgWin = average(winners.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList()));
        BigDecimal avgLoss = average(losers.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList())).abs();
        if (avgWin.compareTo(BigDecimal.ZERO) == 0) return null;

        BigDecimal ratio = avgLoss.divide(avgWin.max(BigDecimal.ONE), 4, RoundingMode.HALF_UP);
        if (ratio.compareTo(BigDecimal.valueOf(1.4)) < 0) return null;

        BigDecimal confidence = confidenceFromEffect(ratio.subtract(BigDecimal.ONE), outcomes.size());
        return new PatternInsight(
            "Loss Aversion",
            "Loss Aversion",
            confidence,
            statusFromConfidence(confidence, outcomes.size()),
            ratio.multiply(BigDecimal.valueOf(100)),
            outcomes.size(),
            "Average loss magnitude materially exceeds average win"
        );
    }

    private PatternInsight detectAggressiveSizing(List<TradeOutcome> outcomes) {
        if (outcomes.size() < 8) return null;
        List<TradeOutcome> sorted = outcomes.stream()
            .sorted(Comparator.comparing(TradeOutcome::notional).reversed())
            .collect(Collectors.toList());
        int topCount = Math.max(3, (int) Math.ceil(sorted.size() * 0.25));
        List<TradeOutcome> top = sorted.subList(0, topCount);

        BigDecimal topReturn = average(top.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList()));
        BigDecimal overallReturn = average(outcomes.stream().map(TradeOutcome::returnPercent).collect(Collectors.toList()));
        BigDecimal delta = overallReturn.subtract(topReturn).abs();
        if (delta.compareTo(BigDecimal.valueOf(3)) < 0) return null;

        BigDecimal confidence = confidenceFromEffect(delta.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP), outcomes.size());
        return new PatternInsight(
            "Aggressive Sizing Bias",
            "Sizing",
            confidence,
            statusFromConfidence(confidence, outcomes.size()),
            delta,
            outcomes.size(),
            "Largest trades underperform overall average"
        );
    }

    private PatternInsight detectRecencyBias(List<TradeOutcome> outcomes) {
        if (outcomes.size() < 12) return null;
        List<TradeOutcome> sorted = outcomes.stream()
            .sorted(Comparator.comparing(TradeOutcome::exitTime))
            .collect(Collectors.toList());
        int recentCount = Math.min(10, sorted.size() / 2);
        List<TradeOutcome> recent = sorted.subList(sorted.size() - recentCount, sorted.size());
        List<TradeOutcome> prior = sorted.subList(0, sorted.size() - recentCount);

        BigDecimal recentWinRate = winRate(recent);
        BigDecimal priorWinRate = winRate(prior);
        BigDecimal delta = recentWinRate.subtract(priorWinRate).abs();
        if (delta.compareTo(BigDecimal.valueOf(15)) < 0) return null;

        BigDecimal confidence = confidenceFromEffect(delta.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP), outcomes.size());
        return new PatternInsight(
            "Recency Bias",
            "Recency",
            confidence,
            statusFromConfidence(confidence, outcomes.size()),
            delta,
            outcomes.size(),
            "Recent trade outcomes deviate sharply from baseline"
        );
    }

    private PatternInsight detectConfirmationBias(List<TradeOutcome> outcomes) {
        List<TradeOutcome> sorted = outcomes.stream()
            .sorted(Comparator.comparing(TradeOutcome::exitTime))
            .collect(Collectors.toList());
        if (sorted.size() < 8) return null;

        int repeatedAfterLoss = 0;
        for (int i = 1; i < sorted.size(); i++) {
            TradeOutcome prev = sorted.get(i - 1);
            TradeOutcome current = sorted.get(i);
            if (prev.ticker().equalsIgnoreCase(current.ticker())
                && !prev.win()
                && prev.exitTime() != null
                && current.exitTime() != null
                && prev.exitTime().plusDays(7).isAfter(current.exitTime())) {
                repeatedAfterLoss++;
            }
        }

        if (repeatedAfterLoss < 2) return null;
        BigDecimal rate = BigDecimal.valueOf(repeatedAfterLoss * 100.0 / sorted.size());
        BigDecimal confidence = confidenceFromEffect(rate.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP), sorted.size());
        return new PatternInsight(
            "Confirmation Bias",
            "Confirmation",
            confidence,
            statusFromConfidence(confidence, sorted.size()),
            rate,
            sorted.size(),
            "Repeated trades on same ticker shortly after losses"
        );
    }

    private PatternInsight detectConcentrationBias(List<TradeOutcome> outcomes) {
        if (outcomes.size() < 8) return null;
        Map<String, Long> counts = outcomes.stream()
            .collect(Collectors.groupingBy(TradeOutcome::ticker, Collectors.counting()));
        Map.Entry<String, Long> top = counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .orElse(null);
        if (top == null) return null;
        BigDecimal share = BigDecimal.valueOf(top.getValue() * 100.0 / outcomes.size()).setScale(2, RoundingMode.HALF_UP);
        if (share.compareTo(BigDecimal.valueOf(40)) < 0) return null;
        BigDecimal confidence = confidenceFromEffect(share.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP), outcomes.size());
        return new PatternInsight(
            "Concentration Bias",
            "Concentration",
            confidence,
            statusFromConfidence(confidence, outcomes.size()),
            share,
            outcomes.size(),
            "Top ticker represents a large share of trades"
        );
    }

    private PatternInsight detectOvertrading(List<TradeOutcome> outcomes) {
        if (outcomes.size() < 10) return null;
        LocalDateTime first = outcomes.stream().map(TradeOutcome::exitTime).min(LocalDateTime::compareTo).orElse(null);
        LocalDateTime last = outcomes.stream().map(TradeOutcome::exitTime).max(LocalDateTime::compareTo).orElse(null);
        if (first == null || last == null) return null;
        long days = Math.max(1, Duration.between(first, last).toDays());
        BigDecimal tradesPerWeek = BigDecimal.valueOf(outcomes.size() * 7.0 / days).setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgHold = average(outcomes.stream().map(TradeOutcome::daysHeld).collect(Collectors.toList()));
        if (tradesPerWeek.compareTo(BigDecimal.valueOf(6)) < 0 || avgHold.compareTo(BigDecimal.valueOf(5)) > 0) return null;
        BigDecimal confidence = confidenceFromEffect(tradesPerWeek.divide(BigDecimal.valueOf(20), 4, RoundingMode.HALF_UP), outcomes.size());
        return new PatternInsight(
            "Overtrading Tendency",
            "Overtrading",
            confidence,
            statusFromConfidence(confidence, outcomes.size()),
            tradesPerWeek,
            outcomes.size(),
            "High trade frequency with short average holds"
        );
    }

    private List<BehaviorMetricDTO> buildSummaryMetrics(BigDecimal winRate,
                                                        BigDecimal avgHoldDays,
                                                        BigDecimal avgReturnPercent,
                                                        BigDecimal avgDrawdownPercent,
                                                        BigDecimal medianReturnPercent,
                                                        BigDecimal returnVolatility,
                                                        BigDecimal riskAdjustedReturn,
                                                        int totalDecisions,
                                                        int closedDecisions) {
        List<BehaviorMetricDTO> metrics = new ArrayList<>();
        metrics.add(BehaviorMetricDTO.builder().metricName("Win Rate").metricKey("winRate").metricValue(winRate).metricUnit("%" ).build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Avg Hold Days").metricKey("avgHoldDays").metricValue(avgHoldDays).metricUnit("days").build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Avg Return %").metricKey("avgReturnPercent").metricValue(avgReturnPercent).metricUnit("%" ).build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Median Return %").metricKey("medianReturnPercent").metricValue(medianReturnPercent).metricUnit("%" ).build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Return Volatility").metricKey("returnVolatility").metricValue(returnVolatility).metricUnit("%" ).build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Risk-Adjusted Return").metricKey("riskAdjustedReturn").metricValue(riskAdjustedReturn).metricUnit("ratio").build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Avg Drawdown %").metricKey("avgDrawdownPercent").metricValue(avgDrawdownPercent).metricUnit("%" ).build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Total Decisions").metricKey("totalDecisions").metricValue(BigDecimal.valueOf(totalDecisions)).metricUnit("count").build());
        metrics.add(BehaviorMetricDTO.builder().metricName("Closed Decisions").metricKey("closedDecisions").metricValue(BigDecimal.valueOf(closedDecisions)).metricUnit("count").build());
        return metrics;
    }

    private List<AgentReliabilityDTO> buildAgentReliability() {
        Map<String, List<AgentDisagreement>> byAgent = agentDisagreementRepository.findAll().stream()
            .filter(disagreement -> disagreement.getAgent() != null)
            .collect(Collectors.groupingBy(AgentDisagreement::getAgent));

        return byAgent.entrySet().stream()
            .map(entry -> {
                long total = entry.getValue().size();
                long correct = entry.getValue().stream().filter(this::isCorrectOutcome).count();
                BigDecimal accuracy = total == 0
                    ? BigDecimal.ZERO
                    : BigDecimal.valueOf(correct * 100.0 / total).setScale(2, RoundingMode.HALF_UP);
                AgentAssessment.AgentType agentType = parseAgentType(entry.getKey());
                if (agentType == null) return null;
                return AgentReliabilityDTO.builder()
                    .agentType(agentType)
                    .accuracyPercent(accuracy)
                    .disagreements((int) total)
                    .updatedAt(LocalDateTime.now())
                    .build();
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    private boolean isCorrectOutcome(AgentDisagreement disagreement) {
        if (disagreement.getOutcome() == null) return false;
        String normalized = disagreement.getOutcome().trim().toUpperCase();
        return normalized.contains("CORRECT") || normalized.contains("RIGHT") || normalized.contains("WIN");
    }

    private AgentAssessment.AgentType parseAgentType(String raw) {
        if (raw == null) return null;
        try {
            String normalized = raw.trim().replace(" ", "_").replace("-", "_").toUpperCase();
            return AgentAssessment.AgentType.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private BigDecimal confidenceFromEffect(BigDecimal effect, int sampleSize) {
        BigDecimal sampleFactor = BigDecimal.valueOf(Math.min(1.0, sampleSize / 30.0));
        BigDecimal scaled = effect.multiply(sampleFactor).multiply(BigDecimal.valueOf(100));
        return scaled.min(BigDecimal.valueOf(100)).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private BehaviorPattern.ValidationStatus statusFromConfidence(BigDecimal confidence, int sampleSize) {
        if (sampleSize >= 15 && confidence.compareTo(BigDecimal.valueOf(70)) >= 0) {
            return BehaviorPattern.ValidationStatus.CONFIRMED;
        }
        if (sampleSize >= 8 && confidence.compareTo(BigDecimal.valueOf(45)) >= 0) {
            return BehaviorPattern.ValidationStatus.HYPOTHESIS;
        }
        return BehaviorPattern.ValidationStatus.DISPUTED;
    }

    private List<TimeBucket> buildTimeBuckets(LocalDate startDate, LocalDate endDate) {
        List<TimeBucket> buckets = new ArrayList<>();
        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        LocalDate start = startDate == null ? end.minusWeeks(5) : startDate;

        LocalDate cursor = start;
        int index = 1;
        while (!cursor.isAfter(end)) {
            LocalDate bucketEnd = cursor.plusWeeks(1);
            buckets.add(new TimeBucket(cursor.atStartOfDay(), bucketEnd.atStartOfDay(), "W" + index));
            cursor = bucketEnd;
            index++;
        }
        return buckets;
    }

    private List<BigDecimal> padSeries(List<BigDecimal> values, int size) {
        List<BigDecimal> padded = new ArrayList<>(values);
        while (padded.size() < size) {
            padded.add(BigDecimal.ZERO);
        }
        return padded;
    }

    private static final class TimingInsight {
        private final Integer bestHour;
        private final Integer worstHour;

        private TimingInsight(Integer bestHour, Integer worstHour) {
            this.bestHour = bestHour;
            this.worstHour = worstHour;
        }

        private Integer bestHour() {
            return bestHour;
        }

        private Integer worstHour() {
            return worstHour;
        }
    }

    private static final class PatternInsight {
        private final String name;
        private final String biasType;
        private final BigDecimal confidence;
        private final BehaviorPattern.ValidationStatus status;
        private final BigDecimal impact;
        private final int sampleSize;
        private final String evidence;

        private PatternInsight(String name,
                               String biasType,
                               BigDecimal confidence,
                               BehaviorPattern.ValidationStatus status,
                               BigDecimal impact,
                               int sampleSize,
                               String evidence) {
            this.name = name;
            this.biasType = biasType;
            this.confidence = confidence;
            this.status = status;
            this.impact = impact;
            this.sampleSize = sampleSize;
            this.evidence = evidence;
        }

        private String name() {
            return name;
        }

        private String biasType() {
            return biasType;
        }

        private BigDecimal confidence() {
            return confidence;
        }

        private BehaviorPattern.ValidationStatus status() {
            return status;
        }

        private BigDecimal impact() {
            return impact;
        }

        private int sampleSize() {
            return sampleSize;
        }

        private String evidence() {
            return evidence;
        }
    }

    private static final class TimeBucket {
        private final LocalDateTime start;
        private final LocalDateTime end;
        private final String label;

        private TimeBucket(LocalDateTime start, LocalDateTime end, String label) {
            this.start = start;
            this.end = end;
            this.label = label;
        }

        private LocalDateTime start() {
            return start;
        }

        private LocalDateTime end() {
            return end;
        }

        private String label() {
            return label;
        }
    }

    private static final class TradeLot {
        private final BigDecimal quantity;
        private final BigDecimal price;
        private final LocalDateTime executedAt;

        private TradeLot(BigDecimal quantity, BigDecimal price, LocalDateTime executedAt) {
            this.quantity = quantity;
            this.price = price;
            this.executedAt = executedAt;
        }

        private BigDecimal quantity() {
            return quantity;
        }

        private BigDecimal price() {
            return price;
        }

        private LocalDateTime executedAt() {
            return executedAt;
        }
    }

    private static final class TradeOutcome {
        private final String ticker;
        private final LocalDateTime entryTime;
        private final LocalDateTime exitTime;
        private final BigDecimal returnPercent;
        private final BigDecimal daysHeld;
        private final BigDecimal notional;

        private TradeOutcome(String ticker,
                             LocalDateTime entryTime,
                             LocalDateTime exitTime,
                             BigDecimal returnPercent,
                             BigDecimal daysHeld,
                             BigDecimal notional) {
            this.ticker = ticker;
            this.entryTime = entryTime;
            this.exitTime = exitTime;
            this.returnPercent = returnPercent;
            this.daysHeld = daysHeld;
            this.notional = notional;
        }

        private String ticker() {
            return ticker;
        }

        private LocalDateTime exitTime() {
            return exitTime;
        }

        private BigDecimal returnPercent() {
            return returnPercent;
        }

        private BigDecimal daysHeld() {
            return daysHeld;
        }

        private BigDecimal notional() {
            return notional;
        }

        private boolean win() {
            return returnPercent.compareTo(BigDecimal.ZERO) > 0;
        }
    }
}
