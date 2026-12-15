package com.trainticket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    @NotNull(message = "发车计划不能为空")
    private Long scheduleId;

    @NotNull(message = "席别库存不能为空")
    private Long inventoryId;

    @NotBlank(message = "联系电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "联系电话格式不正确")
    private String contactPhone;

    @NotEmpty(message = "至少填写一位乘车人")
    @Size(max = 4, message = "每笔订单最多预订 4 张车票")
    @Valid
    private List<PassengerRequest> passengers;
}
