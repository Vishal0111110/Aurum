package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class AgentConfigDTO {
    private Long id;
    private String agentType;
    private boolean active;
    private String sensitivity;
    private Integer updateFrequencyMinutes;
    private Map<String, Object> focusAreas;
    private LocalDateTime updatedAt;
}
