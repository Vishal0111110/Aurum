package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DecisionNoteDTO {
    private Long id;
    private Long decisionEntryId;
    private String note;
    private LocalDateTime createdAt;
}
