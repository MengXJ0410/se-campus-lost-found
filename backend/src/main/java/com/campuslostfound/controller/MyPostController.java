package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.PostRequest;
import com.campuslostfound.dto.PostView;
import com.campuslostfound.enums.PostStatus;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/my/posts")
@RequiredArgsConstructor
public class MyPostController {

    private final PostService postService;

    @GetMapping
    public ApiResponse<PageResult<PostView>> list(@AuthenticationPrincipal AuthUser user,
                                                  @RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) PostStatus status,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(postService.searchMine(user.id(), keyword, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<PostView> detail(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return ApiResponse.success(postService.getMine(user.id(), id));
    }

    @PutMapping("/{id}")
    public ApiResponse<PostView> update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                        @Valid @RequestBody PostRequest request) {
        return ApiResponse.success("信息已更新并重新提交审核", postService.update(user.id(), id, request));
    }

    @PatchMapping("/{id}/off-shelf")
    public ApiResponse<PostView> offShelf(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return ApiResponse.success("信息已下架，待处理的认领申请已自动关闭", postService.offShelf(user.id(), id));
    }

    @PatchMapping("/{id}/relist")
    public ApiResponse<PostView> relist(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return ApiResponse.success("信息已重新公示", postService.relist(user.id(), id));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        postService.deleteMine(user.id(), id);
        return ApiResponse.success("信息已删除", null);
    }
}
