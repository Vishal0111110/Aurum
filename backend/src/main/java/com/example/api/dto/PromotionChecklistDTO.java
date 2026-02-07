package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PromotionChecklistDTO {
    private Long hypothesisId;
    private boolean minBacktestMet;
    private boolean sharpeMet;
    private boolean capitalRelevanceMet;
    private Integer paperTradingDays;
    private Integer requiredPaperTradingDays;
    private boolean readyForPromotion;
    private LocalDateTime updatedAt;
}
