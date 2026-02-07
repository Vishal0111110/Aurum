package com.example.api.dto;

import com.example.domain.entity.Hypothesis;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class HypothesisDTO {
    private Long id;
    private String name;
    private Hypothesis.Status status;
    private String objective;
    private Map<String, Object> constraints;
    private Map<String, Object> failureCriteria;
    private String timeHorizonUnit;
    private Integer confidence;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
