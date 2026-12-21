package com.campuslostfound.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostOffShelfRequest {

    @Size(max = 200, message = "下架原因不能超过 200 个字符")
    private String auditRemark;
}
