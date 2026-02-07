package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class BehaviorHeatmapDTO {
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean demo;
    private List<String> periods;
    private List<BehaviorHeatmapRowDTO> rows;
}
