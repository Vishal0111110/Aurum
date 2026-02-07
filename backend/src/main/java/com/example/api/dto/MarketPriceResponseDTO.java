package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for market data (current price)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Current market price")
public class MarketPriceResponseDTO {

    @Schema(description = "Asset ticker symbol", example = "AAPL")
    private String ticker;

    @Schema(description = "Current price per unit", example = "182.10000000")
    private BigDecimal price;

    @Schema(description = "Price source (YAHOO, CACHE)", example = "YAHOO")
    private String source;

    @Schema(description = "Timestamp when price was captured")
    private LocalDateTime capturedAt;

    @Schema(description = "Age of price data in seconds", example = "120")
    private Long ageInSeconds;

    @Schema(description = "Whether price is stale (older than 1 hour)", example = "false")
    private Boolean isStale;
}
