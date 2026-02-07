package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AgentDisagreementDTO {
    private Long id;
    private String agent;
    private String decision;
    private String outcome;
    private LocalDateTime recordedAt;
}
