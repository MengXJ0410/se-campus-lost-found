package com.campuslostfound.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LocationView {
    private Long id;
    private String name;
    private String area;
    private Integer sortOrder;
    private Integer status;
    private Long postCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
