package com.campuslostfound.unit;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.dto.ClaimCreateRequest;
import com.campuslostfound.dto.ClaimReviewRequest;
import com.campuslostfound.entity.ClaimApplication;
import com.campuslostfound.entity.ItemPost;
import com.campuslostfound.enums.ClaimStatus;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.mapper.ClaimMapper;
import com.campuslostfound.mapper.ItemPostMapper;
import com.campuslostfound.mapper.UserMapper;
import com.campuslostfound.service.ClaimService;
import com.campuslostfound.service.NotificationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
 * 认领申请业务规则与权限边界的单元测试。
 */
@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

    @Mock
    private ClaimMapper claimMapper;
    @Mock
    private ItemPostMapper postMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ClaimService claimService;

    private ItemPost publishedPost(long id, long publisherId) {
        ItemPost post = new ItemPost();
        post.setId(id);
        post.setPublisherId(publisherId);
        post.setTitle("捡到一张校园卡");
        post.setStatus(PostStatus.PUBLISHED);
        return post;
    }

    private ClaimApplication claim(long id, long postId, long claimantId, long publisherId, ClaimStatus status) {
        ClaimApplication claim = new ClaimApplication();
        claim.setId(id);
        claim.setPostId(postId);
        claim.setClaimantId(claimantId);
        claim.setPublisherId(publisherId);
        claim.setStatus(status);
        return claim;
    }

    private ClaimCreateRequest createRequest(long postId) {
        ClaimCreateRequest request = new ClaimCreateRequest();
        request.setPostId(postId);
        request.setProofDescription("卡面姓名尾字为琪，卡套为透明磨砂款，学号后四位为 3201。");
        request.setContactPhone("13923456789");
        return request;
    }

    @Test
    @DisplayName("不能对自己发布的信息提交认领申请")
    void shouldRejectClaimOnOwnPost() {
        when(postMapper.findByIdForUpdate(10L)).thenReturn(publishedPost(10L, 1L));
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.createClaim(1L, createRequest(10L)));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("不能对自己发布的信息"));
        verifyNoInteractions(claimMapper);
    }

    @Test
    @DisplayName("同一用户对同一信息已有待审核/待交接申请时不得重复提交")
    void shouldRejectDuplicateActiveClaim() {
        when(postMapper.findByIdForUpdate(10L)).thenReturn(publishedPost(10L, 2L));
        when(claimMapper.findActiveByPostAndClaimant(10L, 1L))
                .thenReturn(claim(3L, 10L, 1L, 2L, ClaimStatus.PENDING));
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.createClaim(1L, createRequest(10L)));
        assertEquals(409, ex.getStatus());
        assertTrue(ex.getMessage().contains("请勿重复提交"));
        verify(claimMapper, never()).insert(any());
    }

    @Test
    @DisplayName("非公示中信息不可提交认领申请")
    void shouldRejectClaimOnReservedPost() {
        ItemPost post = publishedPost(11L, 2L);
        post.setStatus(PostStatus.RESERVED);
        when(postMapper.findByIdForUpdate(11L)).thenReturn(post);
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.createClaim(1L, createRequest(11L)));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("不在公示中"));
        verifyNoInteractions(claimMapper);
    }

    @Test
    @DisplayName("驳回认领申请必须填写审核备注")
    void shouldRequireRemarkWhenRejectingClaim() {
        when(claimMapper.findById(5L)).thenReturn(claim(5L, 10L, 1L, 2L, ClaimStatus.PENDING));
        when(postMapper.findByIdForUpdate(10L)).thenReturn(publishedPost(10L, 2L));
        when(claimMapper.findByIdForUpdate(5L)).thenReturn(claim(5L, 10L, 1L, 2L, ClaimStatus.PENDING));
        ClaimReviewRequest request = new ClaimReviewRequest();
        request.setApproved(false);
        request.setReviewRemark("  ");
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.reject(2L, 5L, request));
        assertEquals(400, ex.getStatus());
        assertTrue(ex.getMessage().contains("驳回认领申请时请填写审核备注"));
        verify(claimMapper, never()).reject(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("仅 APPROVED 状态的申请可以确认归还")
    void shouldRejectCompleteWhenNotApproved() {
        when(claimMapper.findById(6L)).thenReturn(claim(6L, 10L, 1L, 2L, ClaimStatus.PENDING));
        when(postMapper.findByIdForUpdate(10L)).thenReturn(publishedPost(10L, 2L));
        when(claimMapper.findByIdForUpdate(6L)).thenReturn(claim(6L, 10L, 1L, 2L, ClaimStatus.PENDING));
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.complete(2L, 6L, null));
        assertEquals(409, ex.getStatus());
        assertTrue(ex.getMessage().contains("仅已通过审核且待交接"));
        verify(claimMapper, never()).complete(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("非申请人与发布者不能查看认领详情，返回 404 避免泄露")
    void shouldHideClaimFromUnrelatedUser() {
        when(claimMapper.findById(5L)).thenReturn(claim(5L, 10L, 1L, 2L, ClaimStatus.PENDING));
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.getMyClaim(9L, 5L));
        assertEquals(404, ex.getStatus());
        assertTrue(ex.getMessage().contains("认领申请不存在"));
    }

    @Test
    @DisplayName("已撤销的认领申请不可再次撤销")
    void shouldRejectCancellingCancelledClaim() {
        when(claimMapper.findById(7L)).thenReturn(claim(7L, 10L, 1L, 2L, ClaimStatus.CANCELLED));
        when(postMapper.findByIdForUpdate(10L)).thenReturn(publishedPost(10L, 2L));
        when(claimMapper.findByIdForUpdate(7L)).thenReturn(claim(7L, 10L, 1L, 2L, ClaimStatus.CANCELLED));
        BusinessException ex = assertThrows(BusinessException.class, () -> claimService.cancel(1L, 7L, null));
        assertEquals(409, ex.getStatus());
        assertTrue(ex.getMessage().contains("不可撤销"));
        verify(claimMapper, never()).cancel(anyLong(), anyLong(), any(), any());
    }
}
