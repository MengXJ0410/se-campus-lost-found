package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.PostQuery;
import com.campuslostfound.dto.PostRequest;
import com.campuslostfound.dto.PostView;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    /**
     * 公开综合查询：关键词、类型、分类、地点、发生时间范围、排序与分页。
     */
    @GetMapping
    public ApiResponse<PageResult<PostView>> search(@Valid PostQuery query) {
        return ApiResponse.success(postService.searchPublic(query));
    }

    @GetMapping("/{postId}")
    public ApiResponse<PostView> detail(@PathVariable Long postId) {
        return ApiResponse.success(postService.getPublicDetail(postId));
    }

    @PostMapping
    public ApiResponse<PostView> create(@AuthenticationPrincipal AuthUser user,
                                        @Valid @RequestBody PostRequest request) {
        return ApiResponse.success("信息已提交审核，请等待管理员审核", postService.create(user.id(), request));
    }
}
