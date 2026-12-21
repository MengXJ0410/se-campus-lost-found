package com.campuslostfound.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampusLocation {
    private Long id;
    private String name;
    private String area;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
