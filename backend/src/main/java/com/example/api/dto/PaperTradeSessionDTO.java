package com.example.api.dto;

import com.example.domain.entity.PaperTradeSession;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
public class PaperTradeSessionDTO {
    private Long id;
    private Long hypothesisId;
    private PaperTradeSession.Status status;
    private BigDecimal capitalDeployed;
    private Map<String, Object> metrics;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
}
