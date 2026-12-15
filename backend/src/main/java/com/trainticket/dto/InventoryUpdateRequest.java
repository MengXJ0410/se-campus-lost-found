package com.trainticket.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 发车计划库存调整：仅允许修改票价与定员（总库存），
 * 可用库存由系统按“定员 - 有效订单占用量”自动重算，避免人工改库存导致账实不符。
 */
@Data
public class InventoryUpdateRequest {

    @NotNull(message = "票价不能为空")
    @DecimalMin(value = "0.01", message = "票价必须大于 0")
    @Digits(integer = 8, fraction = 2, message = "票价最多保留两位小数")
    private BigDecimal price;

    @NotNull(message = "定员不能为空")
    @Min(value = 0, message = "定员不能小于 0")
    @Max(value = 10000, message = "定员不能超过 10000")
    private Integer totalStock;
}
