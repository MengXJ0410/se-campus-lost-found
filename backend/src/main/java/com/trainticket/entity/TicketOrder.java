package com.trainticket.entity;

import com.trainticket.enums.OrderStatus;
import com.trainticket.enums.PaymentMethod;
import com.trainticket.enums.SeatType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TicketOrder {
    private Long id;
    private String orderNo;
    private Long userId;
    private Long scheduleId;
    private Long inventoryId;
    private SeatType seatType;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal totalAmount;
    private String contactPhone;
    private OrderStatus status;
    private PaymentMethod paymentMethod;
    private LocalDateTime payDeadline;
    private LocalDateTime payTime;
    private LocalDateTime cancelTime;
    private LocalDateTime refundTime;
    private BigDecimal refundAmount;
    private BigDecimal refundFee;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
