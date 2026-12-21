package com.campuslostfound.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.campuslostfound.enums.UserRole;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    @JsonIgnore
    private String password;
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
    private LocalDateTime updatedAt;
}
