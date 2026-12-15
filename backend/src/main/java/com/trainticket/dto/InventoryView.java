package com.trainticket.dto;

import com.trainticket.enums.SeatType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class InventoryView {

    private Long id;
    private Long scheduleId;
    private SeatType seatType;
    private BigDecimal price;
    private Integer totalStock;
    private Integer availableStock;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getSeatTypeLabel() {
        return seatType == null ? null : seatType.getLabel();
    }

    public Integer getOccupiedStock() {
        if (totalStock == null || availableStock == null) {
            return null;
        }
        return totalStock - availableStock;
    }
}
