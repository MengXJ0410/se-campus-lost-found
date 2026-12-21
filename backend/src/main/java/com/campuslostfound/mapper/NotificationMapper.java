package com.campuslostfound.mapper;

import com.campuslostfound.entity.Notification;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface NotificationMapper {

    int insert(Notification notification);

    Notification findById(Long id);

    List<Notification> search(@Param("userId") Long userId, @Param("unreadOnly") Boolean unreadOnly,
                              @Param("offset") int offset, @Param("size") int size);

    long count(@Param("userId") Long userId, @Param("unreadOnly") Boolean unreadOnly);

    long countUnread(Long userId);

    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    int markAllRead(Long userId);
}
