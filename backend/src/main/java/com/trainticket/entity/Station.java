package com.trainticket.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Station {
    private Long id;
    private String code;
    private String name;
    private String city;
    private String province;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
