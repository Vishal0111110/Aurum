package com.example.api.dto;

import com.example.domain.entity.DecisionEntry;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class DecisionEntryDTO {
    private Long id;
    private LocalDateTime timestamp;
    private String symbol;
    private DecisionEntry.ActionType actionType;
    private String intent;
    private Map<String, Object> constraints;
    private Integer expectedHorizonDays;
    private Integer confidence;
    private String failureDefinition;
    private BigDecimal entryPrice;
    private BigDecimal size;
    private BigDecimal capitalAllocated;
    private BigDecimal riskScore;
    private DecisionEntry.Outcome outcome;
    private boolean locked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
