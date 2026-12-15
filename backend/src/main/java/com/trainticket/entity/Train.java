package com.trainticket.entity;

import com.trainticket.enums.TrainType;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
public class Train {
    private Long id;
    private String trainNo;
    private TrainType trainType;
    private Long startStationId;
    private Long endStationId;
    private LocalTime departTime;
    private LocalTime arriveTime;
    private Integer arriveDayOffset;
    private Integer durationMinutes;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
