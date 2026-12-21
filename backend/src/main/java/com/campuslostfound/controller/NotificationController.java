package com.campuslostfound.controller;

import com.campuslostfound.common.ApiResponse;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.UnreadCountResponse;
import com.campuslostfound.entity.Notification;
import com.campuslostfound.security.AuthUser;
import com.campuslostfound.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ApiResponse<PageResult<Notification>> list(@AuthenticationPrincipal AuthUser user,
                                                      @RequestParam(required = false) Boolean unreadOnly,
                                                      @RequestParam(defaultValue = "1") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(notificationService.list(user.id(), unreadOnly, page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCountResponse> unreadCount(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(new UnreadCountResponse(notificationService.unreadCount(user.id())));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<Notification> markRead(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return ApiResponse.success(notificationService.markRead(user.id(), id));
    }

    @PostMapping("/read-all")
    public ApiResponse<Map<String, Integer>> markAllRead(@AuthenticationPrincipal AuthUser user) {
        int updated = notificationService.markAllRead(user.id());
        return ApiResponse.success("全部通知已标记为已读", Map.of("updated", updated));
    }
}
