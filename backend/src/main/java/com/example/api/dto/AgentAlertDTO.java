package com.example.api.dto;

import com.example.domain.entity.AgentAssessment;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AgentAlertDTO {
    private Long id;
    private AgentAssessment.AgentType agentType;
    private String message;
    private String severity;
    private LocalDateTime timestamp;
}
