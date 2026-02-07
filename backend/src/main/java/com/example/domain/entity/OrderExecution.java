package com.example.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * OrderExecution - execution lifecycle tracking.
 */
@Entity
@Table(name = "order_execution")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderExecution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "symbol", length = 20)
    private String symbol;

    @Column(name = "side", length = 10)
    private String side;

    @Column(name = "quantity", precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "order_type", length = 20)
    private String orderType;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "expected_fill_price", precision = 18, scale = 4)
    private BigDecimal expectedFillPrice;

    @Column(name = "actual_fill_price", precision = 18, scale = 4)
    private BigDecimal actualFillPrice;

    @Column(name = "slippage", precision = 18, scale = 4)
    private BigDecimal slippage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
