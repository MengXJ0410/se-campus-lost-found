package com.campuslostfound.mapper;

import com.campuslostfound.entity.User;
import com.campuslostfound.enums.UserRole;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface UserMapper {

    User findById(Long id);

    User findByUsername(String username);

    int insert(User user);

    int updateLoginTime(@Param("id") Long id, @Param("lastLoginAt") LocalDateTime lastLoginAt);

    int updateProfile(@Param("id") Long id, @Param("realName") String realName,
                      @Param("phone") String phone,
                      @Param("gender") String gender, @Param("grade") String grade,
                      @Param("major") String major, @Param("className") String className,
                      @Param("studentNo") String studentNo);

    int updatePassword(@Param("id") Long id, @Param("password") String password);

    List<User> search(@Param("keyword") String keyword, @Param("role") UserRole role,
                      @Param("status") Integer status,
                      @Param("offset") int offset, @Param("size") int size);

    long countSearch(@Param("keyword") String keyword, @Param("role") UserRole role,
                     @Param("status") Integer status);

    int updateByAdmin(User user);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int resetPassword(@Param("id") Long id, @Param("password") String password);

    long countEnabledAdmins();

    long countPostsByPublisher(@Param("id") Long id);

    long countClaimsByUser(@Param("id") Long id);

    int deleteNotificationsByUser(@Param("id") Long id);

    int deleteById(@Param("id") Long id);
}
