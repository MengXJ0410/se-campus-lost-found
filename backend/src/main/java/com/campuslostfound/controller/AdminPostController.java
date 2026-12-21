package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.PostOffShelfRequest;
import com.campuslostfound.dto.PostReviewRequest;
import com.campuslostfound.dto.PostView;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.enums.PostType;
import com.campuslostfound.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/posts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminPostController {

    private final PostService postService;

    @GetMapping
    public ApiResponse<PageResult<PostView>> list(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) PostStatus status,
                                                  @RequestParam(required = false) PostType postType,
                                                  @RequestParam(required = false) Long categoryId,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(postService.searchAdmin(keyword, status, postType, categoryId, page, size));
    }

    @PostMapping("/{id}/review")
    public ApiResponse<PostView> review(@PathVariable Long id, @Valid @RequestBody PostReviewRequest request) {
        return ApiResponse.success(Boolean.TRUE.equals(request.getApproved()) ? "审核通过，信息已公示" : "已驳回信息",
                postService.review(id, request));
    }

    @PatchMapping("/{id}/off-shelf")
    public ApiResponse<PostView> offShelf(@PathVariable Long id,
                                          @Valid @RequestBody(required = false) PostOffShelfRequest request) {
        return ApiResponse.success("信息已违规下架并通知发布者", postService.adminOffShelf(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        postService.deleteAdmin(id);
        return ApiResponse.success("信息已删除", null);
    }
}
