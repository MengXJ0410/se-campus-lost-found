package com.campuslostfound.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CategoryView {
    private Long id;
    private String name;
    private Integer sortOrder;
    private Integer status;
    private Long postCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
