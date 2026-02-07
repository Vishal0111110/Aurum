package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for position information
 * Includes market value and P&L calculations
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Position holding response")
public class PositionResponseDTO {

    @Schema(description = "Position identifier", example = "1")
    private Long positionId;

    @Schema(description = "Asset ticker symbol", example = "AAPL")
    private String ticker;

    @Schema(description = "Asset type", example = "STOCK")
    private String assetType;

    @Schema(description = "Current holdings quantity", example = "5.00000000")
    private BigDecimal quantity;

    @Schema(description = "Average cost per unit", example = "175.30000000")
    private BigDecimal avgCost;

    @Schema(description = "Current market price per unit", example = "182.10000000")
    private BigDecimal currentPrice;

    @Schema(description = "Total market value (quantity × currentPrice)", example = "910.50000000")
    private BigDecimal marketValue;

    @Schema(description = "Total cost basis (quantity × avgCost)", example = "876.50000000")
    private BigDecimal totalCost;

    @Schema(description = "Unrealized profit/loss", example = "34.00000000")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Return percentage", example = "3.88")
    private BigDecimal returnPercentage;

    @Schema(description = "Position created timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Position last updated timestamp")
    private LocalDateTime updatedAt;
}
