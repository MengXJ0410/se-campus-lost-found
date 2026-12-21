package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.dto.ChangePasswordRequest;
import com.campuslostfound.dto.UpdateProfileRequest;
import com.campuslostfound.dto.UserProfileResponse;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(userService.getProfile(user.id()));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateProfile(@AuthenticationPrincipal AuthUser user,
                                                          @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.success("个人信息已更新", userService.updateProfile(user.id(), request));
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal AuthUser user,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(user.id(), request);
        return ApiResponse.success("密码修改成功", null);
    }
}
