package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.entity.Notification;
import com.campuslostfound.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内通知：创建通知、分页查询、未读数与已读操作。
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationMapper notificationMapper;

    /**
     * 写入一条未读站内通知，由业务事务统一提交或回滚。
     */
    public void notify(Long userId, String type, String title, String content, String relatedType, Long relatedId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRelatedType(relatedType);
        notification.setRelatedId(relatedId);
        notification.setIsRead(0);
        notification.setCreatedAt(LocalDateTime.now());
        notificationMapper.insert(notification);
    }

    public PageResult<Notification> list(Long userId, Boolean unreadOnly, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        long total = notificationMapper.count(userId, unreadOnly);
        int offset = (safePage - 1) * safeSize;
        List<Notification> records = total == 0 ? List.of()
                : notificationMapper.search(userId, unreadOnly, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public long unreadCount(Long userId) {
        return notificationMapper.countUnread(userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Notification markRead(Long userId, Long id) {
        Notification notification = notificationMapper.findById(id);
        if (notification == null || !userId.equals(notification.getUserId())) {
            throw BusinessException.notFound("通知不存在");
        }
        if (!Integer.valueOf(1).equals(notification.getIsRead())) {
            notificationMapper.markRead(id, userId);
            notification.setIsRead(1);
        }
        return notification;
    }

    @Transactional(rollbackFor = Exception.class)
    public int markAllRead(Long userId) {
        return notificationMapper.markAllRead(userId);
    }
}
