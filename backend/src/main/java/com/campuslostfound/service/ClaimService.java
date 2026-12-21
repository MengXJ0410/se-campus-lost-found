package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.ClaimCancelRequest;
import com.campuslostfound.dto.ClaimCompleteRequest;
import com.campuslostfound.dto.ClaimCreateRequest;
import com.campuslostfound.dto.ClaimResponse;
import com.campuslostfound.dto.ClaimReviewRequest;
import com.campuslostfound.entity.ClaimApplication;
import com.campuslostfound.entity.ItemPost;
import com.campuslostfound.entity.User;
import com.campuslostfound.enums.ClaimStatus;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.mapper.ClaimMapper;
import com.campuslostfound.mapper.ItemPostMapper;
import com.campuslostfound.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 认领申请核心业务：提交申请、发布者审核、撤销、确认归还，以及站内通知。
 *
 * <p>一致性设计：提交/审核/撤销/归还均先锁定关键行（认领申请行或信息行）再执行带原状态条件的更新，
 * 保证同一条信息同一时间最多只有一条 APPROVED 申请、交接完成后状态不可回退。</p>
 */
@Service
@RequiredArgsConstructor
public class ClaimService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final ClaimMapper claimMapper;
    private final ItemPostMapper postMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponse createClaim(Long claimantId, ClaimCreateRequest request) {
        ItemPost post = postMapper.findByIdForUpdate(request.getPostId());
        if (post == null) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw BusinessException.badRequest("该信息当前不在公示中，暂不可提交认领申请");
        }
        if (post.getPublisherId().equals(claimantId)) {
            throw BusinessException.badRequest("不能对自己发布的信息提交认领申请");
        }
        if (claimMapper.findActiveByPostAndClaimant(post.getId(), claimantId) != null) {
            throw BusinessException.conflict("你已提交过该信息的认领申请，请勿重复提交");
        }
        LocalDateTime now = LocalDateTime.now();
        ClaimApplication claim = new ClaimApplication();
        claim.setClaimNo(generateClaimNo(now));
        claim.setPostId(post.getId());
        claim.setClaimantId(claimantId);
        claim.setPublisherId(post.getPublisherId());
        claim.setProofDescription(request.getProofDescription().trim());
        claim.setContactPhone(request.getContactPhone().trim());
        claim.setStatus(ClaimStatus.PENDING);
        claim.setCreatedAt(now);
        claim.setUpdatedAt(now);
        claimMapper.insert(claim);

        User claimant = userMapper.findById(claimantId);
        String claimantName = displayName(claimant);
        notificationService.notify(post.getPublisherId(), "CLAIM_SUBMITTED", "收到新的认领申请",
                claimantName + " 对《" + post.getTitle() + "》提交了认领申请，请及时审核。", "CLAIM", claim.getId());
        return claimMapper.findResponseById(claim.getId());
    }

    public PageResult<ClaimResponse> listMyClaims(Long userId, String partyRole, Long postId, ClaimStatus status,
                                                  String keyword, int page, int size) {
        String role = normalizeRole(partyRole);
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = claimMapper.countResponses(userId, role, postId, status, kw);
        int offset = (safePage - 1) * safeSize;
        List<ClaimResponse> records = total == 0 ? List.of()
                : claimMapper.searchResponses(userId, role, postId, status, kw, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public ClaimResponse getMyClaim(Long userId, Long claimId) {
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null || (!userId.equals(claim.getClaimantId()) && !userId.equals(claim.getPublisherId()))) {
            throw BusinessException.notFound("认领申请不存在");
        }
        return claimMapper.findResponseById(claimId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponse approve(Long publisherId, Long claimId, ClaimReviewRequest request) {
        // 统一加锁顺序：先锁信息（item_post），再锁认领申请，避免并发审核/下架时产生死锁
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        ItemPost post = postMapper.findByIdForUpdate(claim.getPostId());
        if (post == null || !publisherId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        claim = claimMapper.findByIdForUpdate(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw BusinessException.conflict("该认领申请已处理，请勿重复操作");
        }
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw BusinessException.conflict("该信息当前不在公示中，无法通过认领申请");
        }
        LocalDateTime now = LocalDateTime.now();
        postMapper.updateStatus(post.getId(), PostStatus.RESERVED, null);
        String remark = normalize(request == null ? null : request.getReviewRemark());
        int updated = claimMapper.approve(claimId, publisherId, remark, now);
        if (updated == 0) {
            throw BusinessException.conflict("认领申请状态已发生变化，请刷新后重试");
        }
        List<ClaimApplication> others = claimMapper.findPendingByPostExcept(post.getId(), claimId);
        if (!others.isEmpty()) {
            String autoRemark = "该物品已有其他同学认领通过，感谢关注。";
            int rejected = claimMapper.rejectPendingByPost(post.getId(), claimId, autoRemark, now);
            if (rejected > 0) {
                for (ClaimApplication other : others) {
                    notificationService.notify(other.getClaimantId(), "CLAIM_REJECTED", "认领申请未通过",
                            "很遗憾，你对《" + post.getTitle() + "》的认领申请未通过：" + autoRemark, "CLAIM", other.getId());
                }
            }
        }
        notificationService.notify(claim.getClaimantId(), "CLAIM_APPROVED", "认领申请已通过",
                "你针对《" + post.getTitle() + "》的认领申请已通过审核，请尽快与发布者联系并约定时间交接物品。"
                        + (remark == null ? "" : "发布者备注：" + remark), "CLAIM", claimId);
        return claimMapper.findResponseById(claimId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponse reject(Long publisherId, Long claimId, ClaimReviewRequest request) {
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        ItemPost post = postMapper.findByIdForUpdate(claim.getPostId());
        claim = claimMapper.findByIdForUpdate(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw BusinessException.conflict("该认领申请已处理，请勿重复操作");
        }
        String remark = normalize(request == null ? null : request.getReviewRemark());
        if (remark == null) {
            throw BusinessException.badRequest("驳回认领申请时请填写审核备注");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = claimMapper.reject(claimId, publisherId, remark, now);
        if (updated == 0) {
            throw BusinessException.conflict("认领申请状态已发生变化，请刷新后重试");
        }
        String title = post == null ? "认领信息" : post.getTitle();
        notificationService.notify(claim.getClaimantId(), "CLAIM_REJECTED", "认领申请未通过",
                "很遗憾，你对《" + title + "》的认领申请未通过：" + remark, "CLAIM", claimId);
        return claimMapper.findResponseById(claimId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponse cancel(Long claimantId, Long claimId, ClaimCancelRequest request) {
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null || !claimantId.equals(claim.getClaimantId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        ItemPost post = postMapper.findByIdForUpdate(claim.getPostId());
        claim = claimMapper.findByIdForUpdate(claimId);
        if (claim == null || !claimantId.equals(claim.getClaimantId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        if (claim.getStatus() != ClaimStatus.PENDING && claim.getStatus() != ClaimStatus.APPROVED) {
            throw BusinessException.conflict("当前状态的认领申请不可撤销");
        }
        boolean wasApproved = claim.getStatus() == ClaimStatus.APPROVED;
        LocalDateTime now = LocalDateTime.now();
        String reason = normalize(request == null ? null : request.getReason());
        if (reason == null) {
            reason = wasApproved ? "申请人撤销了认领申请，信息重新公示。" : "申请人撤销了认领申请。";
        }
        int updated = claimMapper.cancel(claimId, claimantId, reason, now);
        if (updated == 0) {
            throw BusinessException.conflict("认领申请状态已发生变化，请刷新后重试");
        }
        String title = post == null ? "认领信息" : post.getTitle();
        if (wasApproved && post != null && post.getStatus() == PostStatus.RESERVED) {
            postMapper.updateStatus(post.getId(), PostStatus.PUBLISHED, null);
        }
        User claimant = userMapper.findById(claimantId);
        String claimantName = displayName(claimant);
        String content = wasApproved
                ? claimantName + " 撤销了对《" + title + "》的认领申请，信息已重新公示。"
                : claimantName + " 撤销了对《" + title + "》的认领申请。";
        notificationService.notify(claim.getPublisherId(), "CLAIM_CANCELLED", "认领申请已撤销",
                content, "CLAIM", claimId);
        return claimMapper.findResponseById(claimId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponse complete(Long publisherId, Long claimId, ClaimCompleteRequest request) {
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        ItemPost post = postMapper.findByIdForUpdate(claim.getPostId());
        claim = claimMapper.findByIdForUpdate(claimId);
        if (claim == null || !publisherId.equals(claim.getPublisherId())) {
            throw BusinessException.notFound("认领申请不存在");
        }
        if (claim.getStatus() != ClaimStatus.APPROVED) {
            throw BusinessException.conflict("仅已通过审核且待交接的认领申请可以确认归还");
        }
        LocalDateTime now = LocalDateTime.now();
        String remark = normalize(request == null ? null : request.getHandoverRemark());
        int updated = claimMapper.complete(claimId, publisherId, remark, now);
        if (updated == 0) {
            throw BusinessException.conflict("认领申请状态已发生变化，请刷新后重试");
        }
        String title = post == null ? "认领信息" : post.getTitle();
        if (post != null) {
            postMapper.updateStatus(post.getId(), PostStatus.COMPLETED, null);
        }
        notificationService.notify(claim.getClaimantId(), "HANDOVER_COMPLETED", "物品交接已完成",
                "你针对《" + title + "》的认领已确认归还" + (remark == null ? "" : "，交接备注：" + remark)
                        + "。感谢使用量寻失物招领，愿你妥善保管好每一件物品。", "CLAIM", claimId);
        return claimMapper.findResponseById(claimId);
    }

    // ==================== 管理端（只读查询） ====================

    public PageResult<ClaimResponse> listAdminClaims(Long postId, ClaimStatus status, String keyword,
                                                     int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = claimMapper.countResponses(null, null, postId, status, kw);
        int offset = (safePage - 1) * safeSize;
        List<ClaimResponse> records = total == 0 ? List.of()
                : claimMapper.searchResponses(null, null, postId, status, kw, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public ClaimResponse getAdminClaim(Long claimId) {
        ClaimApplication claim = claimMapper.findById(claimId);
        if (claim == null) {
            throw BusinessException.notFound("认领申请不存在");
        }
        return claimMapper.findResponseById(claimId);
    }

    private String normalizeRole(String partyRole) {
        if (partyRole == null || partyRole.isBlank()) {
            return "CLAIMANT";
        }
        String role = partyRole.trim().toUpperCase(Locale.ROOT);
        if (!role.equals("CLAIMANT") && !role.equals("PUBLISHER")) {
            throw BusinessException.badRequest("认领查询角色参数不正确");
        }
        return role;
    }

    private String generateClaimNo(LocalDateTime now) {
        return "CLM" + NO_FORMATTER.format(now) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String displayName(User user) {
        if (user == null) {
            return "一位同学";
        }
        return user.getRealName() == null || user.getRealName().isBlank() ? user.getUsername() : user.getRealName();
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
