package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class DataSourceDTO {
    private Long id;
    private String name;
    private String status;
    private Integer latencyMs;
    private BigDecimal confidenceBand;
    private Integer priorityRank;
    private LocalDateTime updatedAt;
}
