package com.campuslostfound.dto;

import com.campuslostfound.enums.UserRole;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminUserCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "用户名须为 4-20 位字母、数字或下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)\\S{6,32}$", message = "密码须为 6-32 位且同时包含字母和数字")
    private String password;

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "真实姓名不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Pattern(regexp = "^$|^(男|女|保密)$", message = "性别只能为 男、女 或 保密")
    private String gender;

    @Size(max = 20, message = "年级不能超过 20 个字符")
    private String grade;

    @Size(max = 50, message = "专业不能超过 50 个字符")
    private String major;

    @Size(max = 20, message = "班级不能超过 20 个字符")
    private String className;

    @Pattern(regexp = "^$|^[A-Za-z0-9]{4,20}$", message = "学号须为 4-20 位字母或数字")
    private String studentNo;

    @NotNull(message = "角色不能为空")
    private UserRole role;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status;
}
