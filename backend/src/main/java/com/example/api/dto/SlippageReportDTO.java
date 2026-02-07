package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class SlippageReportDTO {
    private BigDecimal averageSlippage;
    private BigDecimal averageSlippagePercent;
    private Map<String, Object> details;
    private LocalDateTime createdAt;
}
