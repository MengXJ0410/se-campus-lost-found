package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.ClaimResponse;
import com.campuslostfound.enums.ClaimStatus;
import com.campuslostfound.service.ClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/claims")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminClaimController {

    private final ClaimService claimService;

    @GetMapping
    public ApiResponse<PageResult<ClaimResponse>> list(@RequestParam(required = false) Long postId,
                                                       @RequestParam(required = false) ClaimStatus status,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(claimService.listAdminClaims(postId, status, keyword, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<ClaimResponse> detail(@PathVariable Long id) {
        return ApiResponse.success(claimService.getAdminClaim(id));
    }
}
