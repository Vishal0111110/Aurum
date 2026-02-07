package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class RiskLimitDTO {
    private BigDecimal maxPositionSizePercent;
    private BigDecimal maxSectorExposurePercent;
    private BigDecimal maxSingleStockRiskAmount;
    private BigDecimal maxSingleStockRiskPercent;
    private BigDecimal dailyLossLimitAmount;
    private BigDecimal dailyLossLimitPercent;
    private boolean requireJournalForLargePositions;
    private boolean requireAgentReview;
    private boolean blockTradesDuringHalt;
    private BigDecimal warnCorrelationPercent;
    private BigDecimal warnDrawdownPercent;
    private LocalDateTime updatedAt;
}
