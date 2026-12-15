package com.trainticket.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ScheduleCreateRequest {

    @NotNull(message = "列车不能为空")
    private Long trainId;

    @NotNull(message = "开行日期不能为空")
    @FutureOrPresent(message = "开行日期不能早于今天")
    private LocalDate scheduleDate;
}
