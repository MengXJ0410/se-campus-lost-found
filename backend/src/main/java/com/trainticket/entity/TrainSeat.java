package com.trainticket.entity;

import com.trainticket.enums.SeatType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TrainSeat {
    private Long id;
    private Long trainId;
    private SeatType seatType;
    private BigDecimal price;
    private Integer defaultStock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
