package com.example.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for error responses
 * Centralized error response format for production-grade API
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Error response")
public class ErrorResponseDTO {

    @Schema(description = "Error timestamp")
    private LocalDateTime timestamp;

    @Schema(description = "HTTP status code", example = "400")
    private Integer status;

    @Schema(description = "Error code for programmatic handling", example = "INSUFFICIENT_QUANTITY")
    private String errorCode;

    @Schema(description = "Human-readable error message", example = "Cannot sell more than held")
    private String message;

    @Schema(description = "API path that caused error", example = "/api/v1/portfolio/positions/sell")
    private String path;

    @Schema(description = "Detailed error trace (only in development)", example = "Null")
    private String trace;
}
