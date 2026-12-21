package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.ClaimCancelRequest;
import com.campuslostfound.dto.ClaimCompleteRequest;
import com.campuslostfound.dto.ClaimCreateRequest;
import com.campuslostfound.dto.ClaimResponse;
import com.campuslostfound.dto.ClaimReviewRequest;
import com.campuslostfound.enums.ClaimStatus;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.ClaimService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/claims")
@RequiredArgsConstructor
public class ClaimController {

    private final ClaimService claimService;

    @PostMapping
    public ApiResponse<ClaimResponse> create(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody ClaimCreateRequest request) {
        return ApiResponse.success("认领申请已提交，请等待发布者审核", claimService.createClaim(user.id(), request));
    }

    /**
     * partyRole：CLAIMANT（我发起的，默认）或 PUBLISHER（我收到的）。
     */
    @GetMapping
    public ApiResponse<PageResult<ClaimResponse>> list(@AuthenticationPrincipal AuthUser user,
                                                       @RequestParam(defaultValue = "CLAIMANT") String partyRole,
                                                       @RequestParam(required = false) Long postId,
                                                       @RequestParam(required = false) ClaimStatus status,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(claimService.listMyClaims(user.id(), partyRole, postId, status, keyword, page, size));
    }

    @GetMapping("/{claimId}")
    public ApiResponse<ClaimResponse> detail(@AuthenticationPrincipal AuthUser user, @PathVariable Long claimId) {
        return ApiResponse.success(claimService.getMyClaim(user.id(), claimId));
    }

    @PostMapping("/{claimId}/approve")
    public ApiResponse<ClaimResponse> approve(@AuthenticationPrincipal AuthUser user, @PathVariable Long claimId,
                                              @Valid @RequestBody ClaimReviewRequest request) {
        return ApiResponse.success("已通过认领申请，信息进入交接中，其余待审核申请已自动关闭",
                claimService.approve(user.id(), claimId, request));
    }

    @PostMapping("/{claimId}/reject")
    public ApiResponse<ClaimResponse> reject(@AuthenticationPrincipal AuthUser user, @PathVariable Long claimId,
                                             @Valid @RequestBody ClaimReviewRequest request) {
        return ApiResponse.success("已驳回认领申请", claimService.reject(user.id(), claimId, request));
    }

    @PostMapping("/{claimId}/cancel")
    public ApiResponse<ClaimResponse> cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long claimId,
                                             @Valid @RequestBody(required = false) ClaimCancelRequest request) {
        return ApiResponse.success("认领申请已撤销", claimService.cancel(user.id(), claimId, request));
    }

    @PostMapping("/{claimId}/complete")
    public ApiResponse<ClaimResponse> complete(@AuthenticationPrincipal AuthUser user, @PathVariable Long claimId,
                                               @Valid @RequestBody(required = false) ClaimCompleteRequest request) {
        return ApiResponse.success("已确认物品归还，认领完成", claimService.complete(user.id(), claimId, request));
    }
}
