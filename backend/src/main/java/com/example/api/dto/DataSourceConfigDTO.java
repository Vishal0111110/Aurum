package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class DataSourceConfigDTO {
    private Long id;
    private String name;
    private String apiKeyStatus;
    private Integer priority;
    private Map<String, Object> useFor;
    private LocalDateTime updatedAt;
}
