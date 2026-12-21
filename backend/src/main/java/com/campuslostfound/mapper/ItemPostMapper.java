package com.campuslostfound.mapper;

import com.campuslostfound.dto.PostView;
import com.campuslostfound.entity.ItemPost;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface ItemPostMapper {

    ItemPost findById(Long id);

    ItemPost findByIdForUpdate(Long id);

    int insert(ItemPost post);

    int update(ItemPost post);

    int updateStatus(@Param("id") Long id, @Param("status") PostStatus status,
                     @Param("auditRemark") String auditRemark);

    int incrementViewCount(Long id);

    int deleteById(Long id);

    long countClaimsByPostId(Long postId);

    PostView findViewById(Long id);

    List<PostView> searchPublic(@Param("keyword") String keyword, @Param("postType") PostType postType,
                                @Param("categoryId") Long categoryId, @Param("locationId") Long locationId,
                                @Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo,
                                @Param("sort") String sort, @Param("offset") int offset, @Param("size") int size);

    long countPublic(@Param("keyword") String keyword, @Param("postType") PostType postType,
                     @Param("categoryId") Long categoryId, @Param("locationId") Long locationId,
                     @Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo);

    List<PostView> searchMine(@Param("publisherId") Long publisherId, @Param("keyword") String keyword,
                              @Param("status") PostStatus status,
                              @Param("offset") int offset, @Param("size") int size);

    long countMine(@Param("publisherId") Long publisherId, @Param("keyword") String keyword,
                   @Param("status") PostStatus status);

    List<PostView> searchAdmin(@Param("keyword") String keyword, @Param("status") PostStatus status,
                               @Param("postType") PostType postType, @Param("categoryId") Long categoryId,
                               @Param("offset") int offset, @Param("size") int size);

    long countAdmin(@Param("keyword") String keyword, @Param("status") PostStatus status,
                    @Param("postType") PostType postType, @Param("categoryId") Long categoryId);
}
