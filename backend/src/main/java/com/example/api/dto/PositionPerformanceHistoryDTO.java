package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for individual position performance history
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Position performance history from purchase date")
public class PositionPerformanceHistoryDTO {

    @Schema(description = "Position ID")
    private Long positionId;

    @Schema(description = "Stock ticker symbol")
    private String ticker;

    @Schema(description = "Current stock price")
    private BigDecimal currentPrice;

    @Schema(description = "Current market value")
    private BigDecimal currentMarketValue;

    @Schema(description = "Total cost basis")
    private BigDecimal costBasis;

    @Schema(description = "Current unrealized PnL")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Current return percentage")
    private BigDecimal returnPercentage;

    @Schema(description = "Purchase date")
    private LocalDateTime purchaseDate;

    @Schema(description = "Historical data points")
    private List<PositionSnapshotPointDTO> dataPoints;
}
