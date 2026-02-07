package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentDebatesDTO {

    private List<AgentDebate> debates;
    private String consensusSummary;
    private LocalDateTime generatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentDebate {
        private String agentName;
        private String agentRole;
        private String avatar;
        private String position; // BULLISH, BEARISH, NEUTRAL
        private String argument;
        private String keyInsight;
        private String recommendation;
        private Integer confidence; // 1-100
        private List<String> supportingEvidence;
        private LocalDateTime timestamp;
    }
}