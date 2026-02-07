package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class BehaviorHeatmapRowDTO {
    private String bias;
    private List<BigDecimal> values;
}
