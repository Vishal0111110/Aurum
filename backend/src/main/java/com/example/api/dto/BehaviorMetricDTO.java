package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class BehaviorMetricDTO {
    private Long id;
    private String metricName;
    private String metricKey;
    private BigDecimal metricValue;
    private String metricUnit;
    private LocalDateTime recordedAt;
}
