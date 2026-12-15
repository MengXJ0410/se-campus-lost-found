package com.trainticket.dto;

import com.trainticket.entity.OrderPassenger;
import com.trainticket.enums.OrderStatus;
import com.trainticket.enums.PaymentMethod;
import com.trainticket.enums.SeatType;
import com.trainticket.enums.TrainType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单视图：包含订单、发车计划快照、乘车人及退票信息，用户端与管理端共用。
 */
@Data
public class OrderResponse {

    private Long id;
    private String orderNo;
    private Long userId;
    private String username;
    private String userRealName;

    private Long scheduleId;
    private Long inventoryId;
    private String trainNo;
    private TrainType trainType;
    private String startStationName;
    private String startStationCity;
    private String endStationName;
    private String endStationCity;
    private LocalDateTime departDatetime;
    private LocalDateTime arriveDatetime;
    private Integer durationMinutes;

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
    private String refundNo;
    private String refundReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<OrderPassenger> passengers = new ArrayList<>();

    public String getStatusLabel() {
        return status == null ? null : status.getLabel();
    }

    public String getSeatTypeLabel() {
        return seatType == null ? null : seatType.getLabel();
    }

    public String getTrainTypeLabel() {
        return trainType == null ? null : trainType.getLabel();
    }

    public String getPaymentMethodLabel() {
        return paymentMethod == null ? null : paymentMethod.getLabel();
    }
}
