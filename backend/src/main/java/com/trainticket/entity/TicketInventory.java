package com.trainticket.entity;

import com.trainticket.enums.SeatType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TicketInventory {
    private Long id;
    private Long scheduleId;
    private SeatType seatType;
    private BigDecimal price;
    private Integer totalStock;
    private Integer availableStock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
