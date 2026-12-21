package com.campuslostfound.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimReviewRequest {

    @NotNull(message = "审核结论不能为空")
    private Boolean approved;

    @Size(max = 200, message = "审核备注不能超过 200 个字符")
    private String reviewRemark;
}
