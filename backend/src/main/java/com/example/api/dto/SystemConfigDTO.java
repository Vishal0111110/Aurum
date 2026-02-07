package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SystemConfigDTO {
    private String defaultMode;
    private boolean autoSwitchToLive;
    private Integer dataRetentionYears;
    private Integer researchArchiveMonths;
    private String calculationVersion;
    private LocalDateTime updatedAt;
}
