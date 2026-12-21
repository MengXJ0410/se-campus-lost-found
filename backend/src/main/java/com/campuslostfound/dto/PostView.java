package com.campuslostfound.dto;

import com.campuslostfound.entity.ItemImage;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class PostView {

    private Long id;
    private PostType postType;
    private String title;
    private String description;
    private Long categoryId;
    private String categoryName;
    private Long locationId;
    private String locationName;
    private String locationArea;
    private String placeDetail;
    private LocalDateTime eventTime;
    private Long publisherId;
    private String publisherUsername;
    private String publisherRealName;
    private String coverImage;
    private PostStatus status;
    private String auditRemark;
    private Integer viewCount;
    private Long claimCount;
    private Long pendingClaimCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ItemImage> images = new ArrayList<>();

    public String getPostTypeLabel() {
        return postType == null ? null : postType.getLabel();
    }

    public String getStatusLabel() {
        return status == null ? null : status.getLabel();
    }
}
