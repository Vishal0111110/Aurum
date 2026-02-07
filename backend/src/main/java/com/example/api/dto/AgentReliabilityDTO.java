package com.example.api.dto;

import com.example.domain.entity.AgentAssessment;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class AgentReliabilityDTO {
    private AgentAssessment.AgentType agentType;
    private BigDecimal accuracyPercent;
    private Integer disagreements;
    private LocalDateTime updatedAt;
}
