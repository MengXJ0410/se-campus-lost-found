package com.campuslostfound.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ItemImage {
    private Long id;
    private Long postId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
