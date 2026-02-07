package com.example.api.dto;

import com.example.domain.entity.BehaviorPattern;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class BehaviorPatternDTO {
    private Long id;
    private String name;
    private String biasType;
    private BigDecimal confidence;
    private BehaviorPattern.ValidationStatus validationStatus;
    private BigDecimal impactScore;
    private Integer sampleSize;
    private String evidenceSummary;
    private LocalDateTime firstDetectedAt;
}
