package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ExposureCreepDTO {
    private String symbol;
    private BigDecimal startSize;
    private BigDecimal currentSize;
    private BigDecimal growthPercent;
    private Integer decisionCount;
    private LocalDateTime detectedAt;
}
