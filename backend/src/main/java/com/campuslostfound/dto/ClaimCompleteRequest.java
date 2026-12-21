package com.campuslostfound.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimCompleteRequest {

    @Size(max = 200, message = "交接备注不能超过 200 个字符")
    private String handoverRemark;
}
