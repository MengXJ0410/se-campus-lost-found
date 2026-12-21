package com.campuslostfound.dto;

import com.campuslostfound.enums.ClaimStatus;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 认领申请视图：包含对应信息快照、发布者/申请人信息、证明与交接信息。
 */
@Data
public class ClaimResponse {

    private Long id;
    private String claimNo;

    private Long postId;
    private PostType postType;
    private PostStatus postStatus;
    private String postTitle;
    private String postCoverImage;
    private String categoryName;
    private String locationName;
    private String placeDetail;
    private LocalDateTime eventTime;

    private Long publisherId;
    private String publisherUsername;
    private String publisherRealName;
    private Long claimantId;
    private String claimantUsername;
    private String claimantRealName;

    private String proofDescription;
    private String contactPhone;
    private ClaimStatus status;
    private String reviewRemark;
    private LocalDateTime reviewedAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime handoverTime;
    private String handoverRemark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public String getStatusLabel() {
        return status == null ? null : status.getLabel();
    }

    public String getPostTypeLabel() {
        return postType == null ? null : postType.getLabel();
    }

    public String getPostStatusLabel() {
        return postStatus == null ? null : postStatus.getLabel();
    }
}
