package com.trainticket.dto;

import com.trainticket.enums.SeatType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TrainSeatRequest {

    @NotNull(message = "席别不能为空")
    private SeatType seatType;

    @NotNull(message = "票价不能为空")
    @DecimalMin(value = "0.01", message = "票价必须大于 0")
    @Digits(integer = 8, fraction = 2, message = "票价最多保留两位小数")
    private BigDecimal price;

    @NotNull(message = "默认库存不能为空")
    @Min(value = 0, message = "默认库存不能小于 0")
    @Max(value = 10000, message = "默认库存不能超过 10000")
    private Integer defaultStock;
}
