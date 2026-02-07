package com.example.api.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
public class BacktestRequestDTO {
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal initialCapital;
    private Map<String, Object> parameters;
}
