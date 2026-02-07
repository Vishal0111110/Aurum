package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
public class StressTestResultRowDTO {
    private String ticker;
    private Map<String, BigDecimal> scenarioResults;
}
