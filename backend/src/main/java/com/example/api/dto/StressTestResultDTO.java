package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class StressTestResultDTO {
    private Long scenarioId;
    private String scenarioName;
    private List<StressTestResultRowDTO> results;
    private LocalDateTime createdAt;
}
