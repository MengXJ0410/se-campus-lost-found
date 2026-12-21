package com.campuslostfound.mapper;

import com.campuslostfound.dto.ClaimResponse;
import com.campuslostfound.entity.ClaimApplication;
import com.campuslostfound.enums.ClaimStatus;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ClaimMapper {

    int insert(ClaimApplication claim);

    ClaimApplication findById(Long id);

    ClaimApplication findByIdForUpdate(Long id);

    ClaimApplication findActiveByPostAndClaimant(@Param("postId") Long postId, @Param("claimantId") Long claimantId);

    ClaimApplication findApprovedByPost(Long postId);

    List<ClaimApplication> findPendingByPostExcept(@Param("postId") Long postId,
                                                   @Param("excludeId") Long excludeId);

    ClaimResponse findResponseById(Long id);

    List<ClaimResponse> searchResponses(@Param("userId") Long userId, @Param("partyRole") String partyRole,
                                        @Param("postId") Long postId, @Param("status") ClaimStatus status,
                                        @Param("keyword") String keyword,
                                        @Param("offset") int offset, @Param("size") int size);

    long countResponses(@Param("userId") Long userId, @Param("partyRole") String partyRole,
                        @Param("postId") Long postId, @Param("status") ClaimStatus status,
                        @Param("keyword") String keyword);

    int approve(@Param("id") Long id, @Param("publisherId") Long publisherId,
                @Param("reviewRemark") String reviewRemark, @Param("now") LocalDateTime now);

    int reject(@Param("id") Long id, @Param("publisherId") Long publisherId,
               @Param("reviewRemark") String reviewRemark, @Param("now") LocalDateTime now);

    int rejectPendingByPost(@Param("postId") Long postId, @Param("excludeId") Long excludeId,
                            @Param("reviewRemark") String reviewRemark, @Param("now") LocalDateTime now);

    int cancel(@Param("id") Long id, @Param("claimantId") Long claimantId,
               @Param("reason") String reason, @Param("now") LocalDateTime now);

    int complete(@Param("id") Long id, @Param("publisherId") Long publisherId,
                 @Param("handoverRemark") String handoverRemark, @Param("now") LocalDateTime now);

    int cancelApprovedByPost(@Param("postId") Long postId, @Param("reason") String reason,
                             @Param("now") LocalDateTime now);
}
