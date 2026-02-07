package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request DTO for selling positions
 * Single Responsibility: handles only sell position requests
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request to sell or reduce an asset position")
public class SellPositionRequestDTO {

    @NotBlank(message = "Ticker cannot be blank")
    @Size(min = 1, max = 20, message = "Ticker must be between 1 and 20 characters")
    @Schema(description = "Asset ticker symbol", example = "AAPL")
    private String ticker;

    @NotNull(message = "Quantity cannot be null")
    @DecimalMin(value = "0.00000001", message = "Quantity must be positive")
    @Schema(description = "Quantity to sell", example = "5.00000000")
    private BigDecimal quantity;

    @NotNull(message = "Price cannot be null")
    @DecimalMin(value = "0.00000001", message = "Price must be positive")
    @Schema(description = "Sale price per unit", example = "182.10000000")
    private BigDecimal price;
}
