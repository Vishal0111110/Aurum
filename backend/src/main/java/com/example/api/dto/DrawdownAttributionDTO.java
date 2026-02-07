package com.example.api.dto;

import com.example.domain.entity.DrawdownAttribution;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class DrawdownAttributionDTO {
    private DrawdownAttribution.SourceType sourceType;
    private String sourceKey;
    private BigDecimal contributionPercent;
    private Map<String, Object> details;
    private LocalDateTime createdAt;
}
