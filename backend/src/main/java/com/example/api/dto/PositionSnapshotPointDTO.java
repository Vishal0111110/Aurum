package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO for a single position snapshot data point
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Single position snapshot data point")
public class PositionSnapshotPointDTO {

    @Schema(description = "Snapshot timestamp")
    private LocalDateTime timestamp;

    @Schema(description = "Stock price at this point")
    private BigDecimal currentPrice;

    @Schema(description = "Market value at this point")
    private BigDecimal marketValue;

    @Schema(description = "Unrealized PnL at this point")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Return percentage at this point")
    private BigDecimal returnPercentage;
}
