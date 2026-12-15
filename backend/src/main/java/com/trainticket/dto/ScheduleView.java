package com.trainticket.dto;

import com.trainticket.enums.ScheduleStatus;
import com.trainticket.enums.TrainType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class ScheduleView {

    private Long id;
    private Long trainId;
    private String trainNo;
    private TrainType trainType;
    private Long startStationId;
    private String startStationName;
    private String startStationCity;
    private Long endStationId;
    private String endStationName;
    private String endStationCity;
    private LocalDateTime departDatetime;
    private LocalDateTime arriveDatetime;
    private Integer durationMinutes;
    private ScheduleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private List<InventoryView> inventories = new ArrayList<>();
    private BigDecimal minPrice;
    private Integer totalAvailable;
    private Boolean bookable;

    public String getTrainTypeLabel() {
        return trainType == null ? null : trainType.getLabel();
    }

    public String getStatusLabel() {
        return status == null ? null : status.getLabel();
    }
}
