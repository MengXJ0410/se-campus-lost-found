package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.PostOffShelfRequest;
import com.campuslostfound.dto.PostQuery;
import com.campuslostfound.dto.PostRequest;
import com.campuslostfound.dto.PostReviewRequest;
import com.campuslostfound.dto.PostView;
import com.campuslostfound.entity.ClaimApplication;
import com.campuslostfound.entity.ItemImage;
import com.campuslostfound.entity.ItemPost;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import com.campuslostfound.mapper.ClaimMapper;
import com.campuslostfound.mapper.ItemImageMapper;
import com.campuslostfound.mapper.ItemPostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 失物/招领信息：公开查询、发布者管理、管理员审核与违规下架。
 */
@Service
@RequiredArgsConstructor
public class PostService {

    private final CategoryService categoryService;
    private final LocationService locationService;
    private final ItemPostMapper postMapper;
    private final ItemImageMapper imageMapper;
    private final ClaimMapper claimMapper;
    private final NotificationService notificationService;

    // ==================== 公开查询 ====================

    public PageResult<PostView> searchPublic(PostQuery query) {
        if (query.getDateFrom() != null && query.getDateTo() != null && query.getDateFrom().isAfter(query.getDateTo())) {
            throw BusinessException.badRequest("开始日期不能晚于结束日期");
        }
        String sort = normalizeSort(query.getSort());
        int page = query.getPage() == null ? 1 : Math.max(query.getPage(), 1);
        int size = query.getSize() == null ? 12 : Math.min(Math.max(query.getSize(), 1), 50);
        String kw = normalize(query.getKeyword());
        LocalDate from = query.getDateFrom();
        LocalDate to = query.getDateTo();
        long total = postMapper.countPublic(kw, query.getPostType(), query.getCategoryId(),
                query.getLocationId(), from, to);
        int offset = (page - 1) * size;
        List<PostView> records = total == 0 ? List.of()
                : postMapper.searchPublic(kw, query.getPostType(), query.getCategoryId(), query.getLocationId(),
                from, to, sort, offset, size);
        fillImages(records);
        return PageResult.of(records, total, page, size);
    }

    public PostView getPublicDetail(Long id) {
        PostView view = postMapper.findViewById(id);
        if (view == null || (view.getStatus() != PostStatus.PUBLISHED
                && view.getStatus() != PostStatus.RESERVED
                && view.getStatus() != PostStatus.COMPLETED)) {
            throw BusinessException.notFound("信息不存在或已下架");
        }
        postMapper.incrementViewCount(id);
        view.setViewCount((view.getViewCount() == null ? 0 : view.getViewCount()) + 1);
        fillImages(new ArrayList<>(List.of(view)));
        return view;
    }

    // ==================== 发布者管理 ====================

    public PageResult<PostView> searchMine(Long userId, String keyword, PostStatus status, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = postMapper.countMine(userId, kw, status);
        int offset = (safePage - 1) * safeSize;
        List<PostView> records = total == 0 ? List.of()
                : postMapper.searchMine(userId, kw, status, offset, safeSize);
        fillImages(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public PostView getMine(Long userId, Long id) {
        ItemPost post = postMapper.findById(id);
        if (post == null || !userId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView create(Long userId, PostRequest request) {
        List<String> images = validateAndGetImages(request);
        ItemPost post = new ItemPost();
        applyRequest(post, request, images);
        post.setPublisherId(userId);
        post.setStatus(PostStatus.PENDING_REVIEW);
        post.setAuditRemark(null);
        postMapper.insert(post);
        saveImages(post.getId(), images);
        return loadView(post.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView update(Long userId, Long id, PostRequest request) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null || !userId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() == PostStatus.RESERVED || post.getStatus() == PostStatus.COMPLETED) {
            throw BusinessException.conflict("交接中或已完成的信息不能编辑");
        }
        List<String> images = validateAndGetImages(request);
        applyRequest(post, request, images);
        // 公示中的信息允许发布者直接修改（如替换真实图片）并立即生效；其余可编辑状态修改后需重新提交审核
        if (post.getStatus() != PostStatus.PUBLISHED) {
            post.setStatus(PostStatus.PENDING_REVIEW);
        }
        post.setAuditRemark(null);
        postMapper.update(post);
        imageMapper.deleteByPostId(id);
        saveImages(id, images);
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView offShelf(Long userId, Long id) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null || !userId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw BusinessException.conflict("仅公示中的信息可以下架");
        }
        postMapper.updateStatus(id, PostStatus.OFF_SHELF, null);
        rejectPendingClaims(post, -1L, "发布者已下架该信息，认领申请自动关闭。", "认领申请已关闭");
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView relist(Long userId, Long id) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null || !userId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() == PostStatus.REJECTED) {
            throw BusinessException.conflict("审核驳回的信息请编辑修改后重新提交审核");
        }
        if (post.getStatus() == PostStatus.PENDING_REVIEW) {
            throw BusinessException.conflict("信息正在审核中，请耐心等待审核结果");
        }
        if (post.getStatus() != PostStatus.OFF_SHELF) {
            throw BusinessException.conflict("当前状态不可重新公示");
        }
        if (post.getAuditRemark() != null && !post.getAuditRemark().isBlank()) {
            throw BusinessException.conflict("该信息已被管理员下架，请编辑修改后重新提交审核");
        }
        postMapper.updateStatus(id, PostStatus.PUBLISHED, null);
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteMine(Long userId, Long id) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null || !userId.equals(post.getPublisherId())) {
            throw BusinessException.notFound("信息不存在");
        }
        if (postMapper.countClaimsByPostId(id) > 0) {
            throw BusinessException.conflict("该信息已有认领申请记录，无法删除，可选择下架");
        }
        postMapper.deleteById(id);
    }

    // ==================== 管理员审核与违规管理 ====================

    public PageResult<PostView> searchAdmin(String keyword, PostStatus status, PostType postType,
                                            Long categoryId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = postMapper.countAdmin(kw, status, postType, categoryId);
        int offset = (safePage - 1) * safeSize;
        List<PostView> records = total == 0 ? List.of()
                : postMapper.searchAdmin(kw, status, postType, categoryId, offset, safeSize);
        fillImages(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView review(Long id, PostReviewRequest request) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() != PostStatus.PENDING_REVIEW) {
            throw BusinessException.conflict("仅待审核的信息可以审核");
        }
        if (Boolean.TRUE.equals(request.getApproved())) {
            postMapper.updateStatus(id, PostStatus.PUBLISHED, null);
            notificationService.notify(post.getPublisherId(), "POST_APPROVED", "信息审核通过",
                    "你发布的《" + post.getTitle() + "》已通过审核并开始公示，感谢你为校园失物招领贡献力量。", "POST", id);
        } else {
            String remark = normalize(request.getAuditRemark());
            if (remark == null) {
                throw BusinessException.badRequest("驳回时请填写审核备注");
            }
            postMapper.updateStatus(id, PostStatus.REJECTED, remark);
            notificationService.notify(post.getPublisherId(), "POST_REJECTED", "信息审核未通过",
                    "你发布的《" + post.getTitle() + "》未通过审核，原因：" + remark + "。请修改后重新提交审核。", "POST", id);
        }
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public PostView adminOffShelf(Long id, PostOffShelfRequest request) {
        ItemPost post = postMapper.findByIdForUpdate(id);
        if (post == null) {
            throw BusinessException.notFound("信息不存在");
        }
        if (post.getStatus() != PostStatus.PUBLISHED && post.getStatus() != PostStatus.RESERVED) {
            throw BusinessException.conflict("仅公示中或交接中的信息可以违规下架");
        }
        LocalDateTime now = LocalDateTime.now();
        String remark = normalize(request == null ? null : request.getAuditRemark());
        if (remark == null) {
            remark = "违反平台信息发布规范";
        }
        ClaimApplication approved = post.getStatus() == PostStatus.RESERVED
                ? claimMapper.findApprovedByPost(id) : null;
        postMapper.updateStatus(id, PostStatus.OFF_SHELF, remark);
        if (approved != null) {
            claimMapper.cancelApprovedByPost(id, "管理员下架信息：" + remark, now);
            notificationService.notify(approved.getClaimantId(), "CLAIM_CANCELLED", "认领申请已取消",
                    "管理员已下架《" + post.getTitle() + "》，本次认领交接已取消，原因：" + remark + "。", "CLAIM", approved.getId());
        }
        rejectPendingClaims(post, -1L, "信息已被管理员下架，认领申请自动关闭。", "认领申请已关闭");
        notificationService.notify(post.getPublisherId(), "POST_OFF_SHELF", "信息已被管理员下架",
                "你发布的《" + post.getTitle() + "》已被管理员下架，原因：" + remark + "。请修改后重新提交审核。", "POST", id);
        return loadView(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAdmin(Long id) {
        ItemPost post = postMapper.findById(id);
        if (post == null) {
            throw BusinessException.notFound("信息不存在");
        }
        if (postMapper.countClaimsByPostId(id) > 0) {
            throw BusinessException.conflict("该信息已有认领申请记录，无法删除，可改为违规下架");
        }
        postMapper.deleteById(id);
    }

    // ==================== 内部辅助 ====================

    private void rejectPendingClaims(ItemPost post, Long excludeClaimId, String remark,
                                     String notificationTitle) {
        List<ClaimApplication> pending = claimMapper.findPendingByPostExcept(post.getId(), excludeClaimId);
        if (pending.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = claimMapper.rejectPendingByPost(post.getId(), excludeClaimId, remark, now);
        if (updated > 0) {
            for (ClaimApplication claim : pending) {
                notificationService.notify(claim.getClaimantId(), "CLAIM_REJECTED", notificationTitle,
                        "你关于《" + post.getTitle() + "》的认领申请已关闭：" + remark, "CLAIM", claim.getId());
            }
        }
    }

    private List<String> validateAndGetImages(PostRequest request) {
        categoryService.requireEnabled(request.getCategoryId());
        locationService.requireEnabled(request.getLocationId());
        if (request.getEventTime().isAfter(LocalDateTime.now().plusMinutes(5))) {
            throw BusinessException.badRequest("丢失/拾获时间不能晚于当前时间");
        }
        if (request.getImageUrls() == null) {
            return List.of();
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String url : request.getImageUrls()) {
            if (url != null && !url.isBlank()) {
                distinct.add(url.trim());
            }
        }
        if (distinct.size() > 5) {
            throw BusinessException.badRequest("最多上传 5 张图片");
        }
        return new ArrayList<>(distinct);
    }

    private void applyRequest(ItemPost post, PostRequest request, List<String> images) {
        post.setPostType(request.getPostType());
        post.setTitle(request.getTitle().trim());
        post.setDescription(request.getDescription().trim());
        post.setCategoryId(request.getCategoryId());
        post.setLocationId(request.getLocationId());
        post.setPlaceDetail(normalize(request.getPlaceDetail()));
        post.setEventTime(request.getEventTime());
        post.setCoverImage(images.isEmpty() ? null : images.get(0));
    }

    private void saveImages(Long postId, List<String> images) {
        if (images.isEmpty()) {
            return;
        }
        List<ItemImage> entities = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            ItemImage image = new ItemImage();
            image.setPostId(postId);
            image.setImageUrl(images.get(i));
            image.setSortOrder(i);
            entities.add(image);
        }
        imageMapper.insertBatch(entities);
    }

    private PostView loadView(Long id) {
        PostView view = postMapper.findViewById(id);
        if (view == null) {
            throw BusinessException.notFound("信息不存在");
        }
        fillImages(new ArrayList<>(List.of(view)));
        return view;
    }

    private void fillImages(List<PostView> views) {
        if (views == null || views.isEmpty()) {
            return;
        }
        List<Long> ids = views.stream().map(PostView::getId).toList();
        Map<Long, List<ItemImage>> grouped = imageMapper.findByPostIds(ids).stream()
                .collect(Collectors.groupingBy(ItemImage::getPostId));
        for (PostView view : views) {
            view.setImages(grouped.getOrDefault(view.getId(), new ArrayList<>()));
        }
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "latest";
        }
        switch (sort.trim().toLowerCase(Locale.ROOT)) {
            case "latest", "created", "createdat":
                return "latest";
            case "eventtime", "event_time", "event":
                return "eventTime";
            default:
                throw BusinessException.badRequest("不支持的排序方式");
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
