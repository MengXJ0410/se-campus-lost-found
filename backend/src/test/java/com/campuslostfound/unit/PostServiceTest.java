package com.campuslostfound.unit;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.dto.PostQuery;
import com.campuslostfound.dto.PostRequest;
import com.campuslostfound.dto.PostReviewRequest;
import com.campuslostfound.dto.PostView;
import com.campuslostfound.entity.CampusLocation;
import com.campuslostfound.entity.Category;
import com.campuslostfound.entity.ItemPost;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import com.campuslostfound.mapper.ClaimMapper;
import com.campuslostfound.mapper.ItemImageMapper;
import com.campuslostfound.mapper.ItemPostMapper;
import com.campuslostfound.service.CategoryService;
import com.campuslostfound.service.LocationService;
import com.campuslostfound.service.NotificationService;
import com.campuslostfound.service.PostService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 信息发布、审核与状态控制的单元测试（Mockito，不启动 Spring 容器）。
 */
@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private CategoryService categoryService;
    @Mock
    private LocationService locationService;
    @Mock
    private ItemPostMapper postMapper;
    @Mock
    private ItemImageMapper imageMapper;
    @Mock
    private ClaimMapper claimMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PostService postService;

    private ItemPost post(Long id, Long publisherId, PostStatus status) {
        ItemPost post = new ItemPost();
        post.setId(id);
        post.setPublisherId(publisherId);
        post.setTitle("测试信息");
        post.setStatus(status);
        return post;
    }

    private PostRequest validRequest() {
        PostRequest request = new PostRequest();
        request.setPostType(PostType.FOUND);
        request.setTitle("捡到一张校园卡");
        request.setDescription("在图书馆一楼大厅捡到一张校园卡，请失主描述卡面信息后提交认领申请。");
        request.setCategoryId(2L);
        request.setLocationId(1L);
        request.setEventTime(LocalDateTime.now().minusHours(1));
        request.setImageUrls(List.of("/uploads/images/demo.png"));
        return request;
    }

    @Test
    @DisplayName("开始日期晚于结束日期时应拒绝查询")
    void shouldRejectInvalidDateRange() {
        PostQuery query = new PostQuery();
        query.setDateFrom(LocalDate.now());
        query.setDateTo(LocalDate.now().minusDays(1));
        BusinessException ex = assertThrows(BusinessException.class, () -> postService.searchPublic(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("开始日期不能晚于结束日期"));
        verifyNoInteractions(postMapper);
    }

    @Test
    @DisplayName("不支持的排序方式应拒绝查询")
    void shouldRejectUnknownSort() {
        PostQuery query = new PostQuery();
        query.setSort("hot");
        BusinessException ex = assertThrows(BusinessException.class, () -> postService.searchPublic(query));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("排序方式"));
        verifyNoInteractions(postMapper);
    }

    @Test
    @DisplayName("待审核/驳回/已下架信息不应通过公开详情接口访问")
    void shouldHideNonPublicPostDetail() {
        PostView view = new PostView();
        view.setId(10L);
        view.setStatus(PostStatus.PENDING_REVIEW);
        when(postMapper.findViewById(10L)).thenReturn(view);

        BusinessException ex = assertThrows(BusinessException.class, () -> postService.getPublicDetail(10L));
        assertEquals(404, ex.getStatus());
        verify(postMapper, never()).incrementViewCount(anyLong());
    }

    @Test
    @DisplayName("交接中的信息不能直接编辑，需待交接完成或由另一方撤销")
    void shouldRejectEditingReservedPost() {
        when(postMapper.findByIdForUpdate(5L)).thenReturn(post(5L, 1L, PostStatus.RESERVED));
        BusinessException ex = assertThrows(BusinessException.class, () -> postService.update(1L, 5L, validRequest()));
        assertEquals(409, ex.getStatus());
        assertTrue(ex.getMessage().contains("交接中或已完成的信息不能编辑"));
        verify(postMapper, never()).update(any());
    }

    @Test
    @DisplayName("驳回信息时必须填写审核备注")
    void shouldRequireRemarkWhenRejectingPost() {
        when(postMapper.findByIdForUpdate(6L)).thenReturn(post(6L, 3L, PostStatus.PENDING_REVIEW));
        PostReviewRequest request = new PostReviewRequest();
        request.setApproved(false);
        request.setAuditRemark("   ");
        BusinessException ex = assertThrows(BusinessException.class, () -> postService.review(6L, request));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("驳回时请填写审核备注"));
        verify(postMapper, never()).updateStatus(anyLong(), any(), any());
    }

    @Test
    @DisplayName("丢失/拾获时间晚于当前时间时应拒绝发布")
    void shouldRejectFutureEventTimeOnCreate() {
        when(categoryService.requireEnabled(2L)).thenReturn(new Category());
        when(locationService.requireEnabled(1L)).thenReturn(new CampusLocation());
        PostRequest request = validRequest();
        request.setEventTime(LocalDateTime.now().plusHours(2));

        BusinessException ex = assertThrows(BusinessException.class, () -> postService.create(1L, request));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("不能晚于当前时间"));
        verify(postMapper, never()).insert(any());
    }

    @Test
    @DisplayName("被管理员下架的信息不能由发布者直接重新公示")
    void shouldRejectRelistingAdminOffShelfPost() {
        ItemPost post = post(9L, 2L, PostStatus.OFF_SHELF);
        post.setAuditRemark("违反平台信息发布规范");
        when(postMapper.findByIdForUpdate(9L)).thenReturn(post);

        BusinessException ex = assertThrows(BusinessException.class, () -> postService.relist(2L, 9L));
        assertEquals(409, ex.getStatus());
        assertTrue(ex.getMessage().contains("管理员下架"));
        verify(postMapper, never()).updateStatus(anyLong(), any(), any());
    }
}
