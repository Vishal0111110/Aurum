package com.example.api.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class OrderExecutionDTO {
    private Long id;
    private String symbol;
    private String side;
    private BigDecimal quantity;
    private String orderType;
    private String status;
    private BigDecimal expectedFillPrice;
    private BigDecimal actualFillPrice;
    private BigDecimal slippage;
    private LocalDateTime createdAt;
}
