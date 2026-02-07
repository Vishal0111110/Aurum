package com.example.api.dto;

import com.example.domain.entity.AgentAssessment;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AgentSignalDTO {
    private Long id;
    private AgentAssessment.AgentType agentType;
    private String action;
    private String symbol;
    private BigDecimal confidence;
    private Integer horizonDays;
    private String rationale;
    private LocalDateTime createdAt;
}
