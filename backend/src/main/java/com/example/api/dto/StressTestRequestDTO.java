package com.example.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class StressTestRequestDTO {
    private String name;
    private BigDecimal volatilityMultiplier;
    private BigDecimal correlationShift;
    private BigDecimal liquidityReductionPercent;
    private Map<String, Object> customFactors;
    private List<String> tickers;
}
