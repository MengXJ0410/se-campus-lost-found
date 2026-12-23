package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.AdminUserCreateRequest;
import com.campuslostfound.dto.AdminUserUpdateRequest;
import com.campuslostfound.dto.ResetPasswordRequest;
import com.campuslostfound.dto.StatusUpdateRequest;
import com.campuslostfound.dto.UserProfileResponse;
import com.campuslostfound.enums.UserRole;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<PageResult<UserProfileResponse>> list(@RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) UserRole role,
                                                             @RequestParam(required = false) Integer status,
                                                             @RequestParam(defaultValue = "1") int page,
                                                             @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(userService.searchUsers(keyword, role, status, page, size));
    }

    @PostMapping
    public ApiResponse<UserProfileResponse> create(@Valid @RequestBody AdminUserCreateRequest request) {
        return ApiResponse.success("用户创建成功", userService.createUser(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<UserProfileResponse> update(@AuthenticationPrincipal AuthUser actor, @PathVariable Long id,
                                                   @Valid @RequestBody AdminUserUpdateRequest request) {
        return ApiResponse.success("用户信息已更新", userService.updateUser(actor.id(), id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<UserProfileResponse> updateStatus(@AuthenticationPrincipal AuthUser actor,
                                                         @PathVariable Long id,
                                                         @Valid @RequestBody StatusUpdateRequest request) {
        return ApiResponse.success("用户状态已更新", userService.updateStatus(actor.id(), id, request.getStatus()));
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.getNewPassword());
        return ApiResponse.success("密码已重置", null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal AuthUser actor, @PathVariable Long id) {
        userService.deleteUser(actor.id(), id);
        return ApiResponse.success("用户已删除", null);
    }
}
