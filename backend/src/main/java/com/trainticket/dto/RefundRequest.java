package com.trainticket.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RefundRequest {

    @Size(max = 200, message = "退票原因不能超过 200 个字符")
    private String reason;
}
