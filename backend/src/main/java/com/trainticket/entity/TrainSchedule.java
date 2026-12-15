package com.trainticket.entity;

import com.trainticket.enums.ScheduleStatus;
import com.trainticket.enums.TrainType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TrainSchedule {
    private Long id;
    private Long trainId;
    private String trainNo;
    private TrainType trainType;
    private Long startStationId;
    private Long endStationId;
    private LocalDateTime departDatetime;
    private LocalDateTime arriveDatetime;
    private ScheduleStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
