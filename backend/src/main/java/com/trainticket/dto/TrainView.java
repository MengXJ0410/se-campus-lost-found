package com.trainticket.dto;

import com.trainticket.entity.TrainSeat;
import com.trainticket.enums.TrainType;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class TrainView {

    private Long id;
    private String trainNo;
    private TrainType trainType;
    private Long startStationId;
    private String startStationName;
    private Long endStationId;
    private String endStationName;
    private LocalTime departTime;
    private LocalTime arriveTime;
    private Integer arriveDayOffset;
    private Integer durationMinutes;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<TrainSeat> seats = new ArrayList<>();

    public String getTrainTypeLabel() {
        return trainType == null ? null : trainType.getLabel();
    }
}
