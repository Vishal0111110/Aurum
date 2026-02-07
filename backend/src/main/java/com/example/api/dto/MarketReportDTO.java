package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketReportDTO {
    private Long id;
    private String title;
    private String reportType;
    private String content;
    private String symbol;
    private LocalDateTime generatedAt;
    private String analyst;
    private String rating;
    private String priceTarget;
}
