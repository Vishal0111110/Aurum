package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response DTO for portfolio performance history over time period
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Portfolio performance history over a time period")
public class PerformanceHistoryResponseDTO {

    @Schema(description = "Time period (today, week, month, ytd, all)")
    private String period;

    @Schema(description = "Current portfolio value")
    private BigDecimal currentValue;

    @Schema(description = "Starting value for the period")
    private BigDecimal startValue;

    @Schema(description = "Change in value over the period")
    private BigDecimal change;

    @Schema(description = "Percentage change over the period")
    private BigDecimal changePercent;

    @Schema(description = "Historical data points")
    private List<PerformanceHistoryPointDTO> dataPoints;
}
