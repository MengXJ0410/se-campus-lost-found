package com.trainticket.dto;

import com.trainticket.enums.ScheduleStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ScheduleStatusRequest {

    @NotNull(message = "计划状态不能为空")
    private ScheduleStatus status;
}
