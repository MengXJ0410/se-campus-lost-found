package com.campuslostfound.dto;

import com.campuslostfound.entity.User;
import com.campuslostfound.enums.UserRole;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserProfileResponse {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String gender;
    private String grade;
    private String major;
    private String className;
    private String studentNo;
    private UserRole role;
    private Integer status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;

    public static UserProfileResponse from(User user) {
        UserProfileResponse response = new UserProfileResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealName(user.getRealName());
        response.setPhone(user.getPhone());
        response.setGender(user.getGender());
        response.setGrade(user.getGrade());
        response.setMajor(user.getMajor());
        response.setClassName(user.getClassName());
        response.setStudentNo(user.getStudentNo());
        response.setRole(user.getRole());
        response.setStatus(user.getStatus());
        response.setLastLoginAt(user.getLastLoginAt());
        response.setCreatedAt(user.getCreatedAt());
        return response;
    }
}
