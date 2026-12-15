package com.trainticket.dto;

import com.trainticket.enums.TrainType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalTime;
import java.util.List;

@Data
public class TrainRequest {

    @NotBlank(message = "车次不能为空")
    @Pattern(regexp = "^[A-Za-z0-9]{1,10}$", message = "车次须为 1-10 位字母或数字")
    private String trainNo;

    @NotNull(message = "列车类型不能为空")
    private TrainType trainType;

    @NotNull(message = "始发站不能为空")
    private Long startStationId;

    @NotNull(message = "终到站不能为空")
    private Long endStationId;

    @NotNull(message = "始发时刻不能为空")
    private LocalTime departTime;

    @NotNull(message = "终到时刻不能为空")
    private LocalTime arriveTime;

    @NotNull(message = "到达日期偏移不能为空")
    @Min(value = 0, message = "到达日期偏移只能为 0 或 1")
    @Max(value = 1, message = "到达日期偏移只能为 0 或 1")
    private Integer arriveDayOffset;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;

    @NotEmpty(message = "至少配置一个席别")
    @Size(max = 6, message = "席别数量不能超过 6 个")
    @Valid
    private List<TrainSeatRequest> seats;
}
