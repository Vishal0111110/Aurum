package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BehaviorSummaryDTO {
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalDateTime lastUpdated;
    private boolean demo;
    private int totalDecisions;
    private int closedDecisions;
    private BigDecimal winRate;
    private BigDecimal avgHoldDays;
    private BigDecimal avgReturnPercent;
    private BigDecimal medianReturnPercent;
    private BigDecimal returnVolatility;
    private BigDecimal riskAdjustedReturn;
    private BigDecimal avgDrawdownPercent;
    private Integer bestHour;
    private Integer worstHour;
    private List<BehaviorPatternDTO> patterns;
    private List<BehaviorMetricDTO> metrics;
    private List<AgentReliabilityDTO> agentReliability;
}
