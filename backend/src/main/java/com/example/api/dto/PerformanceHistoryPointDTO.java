package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for historical performance data point
 * Used in time-series performance history
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Historical performance data point")
public class PerformanceHistoryPointDTO {

    @Schema(description = "Timestamp of data point")
    private LocalDateTime timestamp;

    @Schema(description = "Portfolio value at timestamp", example = "125000.45")
    private BigDecimal portfolioValue;

    @Schema(description = "Cost basis at timestamp", example = "119500.20")
    private BigDecimal costBasis;

    @Schema(description = "Unrealized P&L at timestamp", example = "5500.25")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Return percentage at timestamp", example = "4.60")
    private BigDecimal returnPercentage;
}
