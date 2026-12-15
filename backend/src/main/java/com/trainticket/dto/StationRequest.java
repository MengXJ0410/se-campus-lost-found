package com.trainticket.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StationRequest {

    @NotBlank(message = "车站代码不能为空")
    @Pattern(regexp = "^[A-Za-z]{2,5}$", message = "车站代码须为 2-5 位字母")
    private String code;

    @NotBlank(message = "车站名称不能为空")
    @Size(min = 2, max = 50, message = "车站名称长度须为 2-50 个字符")
    private String name;

    @NotBlank(message = "所在城市不能为空")
    @Size(max = 50, message = "城市名称不能超过 50 个字符")
    private String city;

    @NotBlank(message = "所在省份不能为空")
    @Size(max = 50, message = "省份名称不能超过 50 个字符")
    private String province;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
