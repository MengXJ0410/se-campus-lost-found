package com.campuslostfound.entity;

import com.campuslostfound.enums.ClaimStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ClaimApplication {
    private Long id;
    private String claimNo;
    private Long postId;
    private Long claimantId;
    private Long publisherId;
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
}
