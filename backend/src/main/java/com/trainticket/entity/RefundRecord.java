package com.trainticket.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class RefundRecord {
    private Long id;
    private String refundNo;
    private Long orderId;
    private Long userId;
    private BigDecimal refundAmount;
    private BigDecimal feeAmount;
    private String reason;
    private String status;
    private LocalDateTime createdAt;
}
