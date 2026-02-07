package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class UserPreferenceDTO {
    private String theme;
    private String chartType;
    private String numberFormat;
    private Map<String, Object> notifications;
    private String timeZone;
    private String marketHoursMode;
    private LocalDateTime updatedAt;
}
