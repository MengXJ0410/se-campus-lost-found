package com.campuslostfound.security;

import com.campuslostfound.enums.UserRole;

/**
 * 认证通过后放入 SecurityContext 的当前登录用户信息。
 */
public record AuthUser(Long id, String username, UserRole role) {

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
