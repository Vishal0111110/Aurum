package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for performance metrics
 * Provides current and historical performance data
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Portfolio performance metrics")
public class PerformanceResponseDTO {

    @Schema(description = "Total market value of portfolio", example = "125000.45")
    private BigDecimal totalValue;

    @Schema(description = "Total invested cost basis", example = "119500.20")
    private BigDecimal totalCost;

    @Schema(description = "Unrealized profit/loss", example = "5500.25")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Return percentage", example = "4.60")
    private BigDecimal returnPercentage;

    @Schema(description = "Number of active positions", example = "5")
    private Integer activePositions;

    @Schema(description = "Total transactions executed", example = "42")
    private Long totalTransactions;

    @Schema(description = "Performance calculation timestamp")
    private LocalDateTime calculatedAt;
}
