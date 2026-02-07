package com.example.api.dto;

import com.example.domain.entity.AgentAssessment;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class AgentAssessmentDTO {
    private Long id;
    private AgentAssessment.AgentType agentType;
    private String status;
    private BigDecimal riskScore;
    private Map<String, Object> summary;
    private LocalDateTime createdAt;
}
