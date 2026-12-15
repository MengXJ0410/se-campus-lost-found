package com.trainticket.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OrderPassenger {
    private Long id;
    private Long orderId;
    private String passengerName;
    private String idCard;
    private LocalDateTime createdAt;
}
