package com.example.api.dto;

import com.example.domain.entity.BacktestRun;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class BacktestRunDTO {
    private Long id;
    private Long hypothesisId;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal initialCapital;
    private Map<String, Object> metrics;
    private BacktestRun.Status status;
    private LocalDateTime createdAt;
}
