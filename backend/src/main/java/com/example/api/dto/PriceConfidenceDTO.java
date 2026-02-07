package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PriceConfidenceDTO {
    private Long id;
    private String symbol;
    private BigDecimal currentPrice;
    private BigDecimal lowerBand;
    private BigDecimal upperBand;
    private Integer stalenessSeconds;
    private LocalDateTime capturedAt;
}
