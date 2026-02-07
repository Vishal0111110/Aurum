package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class ArbitrationSummaryDTO {
    private BigDecimal consensusScore;
    private String summary;
    private String minorityOpinion;
    private LocalDateTime createdAt;
}
