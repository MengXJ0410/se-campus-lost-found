package com.campuslostfound.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimCancelRequest {

    @Size(max = 200, message = "撤销原因不能超过 200 个字符")
    private String reason;
}
