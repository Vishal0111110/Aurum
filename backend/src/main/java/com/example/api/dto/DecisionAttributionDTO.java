package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class DecisionAttributionDTO {
    private Long decisionEntryId;
    private BigDecimal currentPnl;
    private BigDecimal returnPercent;
    private Integer daysHeld;
    private BigDecimal drawdownPercent;
    private Map<String, Object> factorAttribution;
    private String horizonStatus;
    private LocalDateTime createdAt;
}
