package com.trainticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PassengerRequest {

    @NotBlank(message = "乘车人姓名不能为空")
    @Size(max = 50, message = "乘车人姓名不能超过 50 个字符")
    private String passengerName;

    @NotBlank(message = "乘车人身份证号不能为空")
    @Pattern(regexp = "^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[\\dXx]$",
            message = "乘车人身份证号格式不正确")
    private String idCard;
}
