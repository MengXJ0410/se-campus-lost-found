package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.CategoryRequest;
import com.campuslostfound.dto.CategoryView;
import com.campuslostfound.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<PageResult<CategoryView>> list(@RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Integer status,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(categoryService.search(keyword, status, page, size));
    }

    @PostMapping
    public ApiResponse<CategoryView> create(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("分类创建成功", categoryService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CategoryView> update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success("分类信息已更新", categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return ApiResponse.success("分类已删除", null);
    }
}
