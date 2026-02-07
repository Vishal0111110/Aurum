package com.example.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarketNewsDTO {
    private Long id;
    private String headline;
    private String summary;
    private String source;
    private String url;
    private LocalDateTime publishedAt;
    private List<String> symbols;
    private String sentiment;
    private Integer relevanceScore;
}
