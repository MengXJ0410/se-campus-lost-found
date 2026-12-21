package com.campuslostfound.entity;

import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ItemPost {
    private Long id;
    private PostType postType;
    private String title;
    private String description;
    private Long categoryId;
    private Long locationId;
    private String placeDetail;
    private LocalDateTime eventTime;
    private Long publisherId;
    private String coverImage;
    private PostStatus status;
    private String auditRemark;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
