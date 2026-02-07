package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class RiskSummaryDTO {
    private BigDecimal riskScore;
    private BigDecimal correlation;
    private BigDecimal valueAtRisk;
    private Map<String, Object> riskTree;
    private LocalDateTime calculatedAt;
}
