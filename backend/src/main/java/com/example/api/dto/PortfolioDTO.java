package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO for Portfolio API operations
 * Separates API contract from domain models (clean architecture)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Portfolio aggregate root")
public class PortfolioDTO {

    @Schema(description = "Portfolio identifier", example = "1")
    private Long portfolioId;

    @NotBlank(message = "Portfolio name cannot be blank")
    @Size(min = 1, max = 100, message = "Portfolio name must be between 1 and 100 characters")
    @Schema(description = "Portfolio name", example = "Primary Portfolio")
    private String name;

    @NotBlank(message = "Base currency cannot be blank")
    @Size(min = 3, max = 3, message = "Currency code must be ISO-4217")
    @Schema(description = "ISO-4217 currency code", example = "USD")
    private String baseCurrency;

    @Schema(description = "Total market value of all positions", example = "125000.45")
    private BigDecimal totalMarketValue;

    @Schema(description = "Total invested cost basis", example = "119500.20")
    private BigDecimal totalCost;

    @Schema(description = "Unrealized profit/loss", example = "5500.25")
    private BigDecimal unrealizedPnL;

    @Schema(description = "Return percentage", example = "4.60")
    private BigDecimal returnPercentage;

    @Schema(description = "Portfolio creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Portfolio last update timestamp")
    private LocalDateTime lastUpdated;
}
