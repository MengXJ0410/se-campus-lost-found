package com.trainticket.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RefundPreviewResponse {

    private boolean refundable;
    private String message;
    private BigDecimal totalAmount;
    private BigDecimal feeRate;
    private BigDecimal feeAmount;
    private BigDecimal refundAmount;
    private Integer quantity;
    private long hoursBeforeDeparture;
}
