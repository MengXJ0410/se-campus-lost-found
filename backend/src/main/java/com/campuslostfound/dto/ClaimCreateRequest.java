package com.campuslostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimCreateRequest {

    @NotNull(message = "信息不能为空")
    private Long postId;

    @NotBlank(message = "请填写物品归属证明")
    @Size(min = 10, max = 1000, message = "归属证明需为 10-1000 个字符，请描述物品特征、丢失/拾获经过等")
    private String proofDescription;

    @NotBlank(message = "请填写联系电话")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "联系电话格式不正确")
    private String contactPhone;
}
