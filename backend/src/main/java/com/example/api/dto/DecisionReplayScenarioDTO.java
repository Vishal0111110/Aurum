package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class DecisionReplayScenarioDTO {
    private Long id;
    private Long decisionEntryId;
    private String scenarioName;
    private Map<String, Object> outcome;
    private LocalDateTime createdAt;
}
