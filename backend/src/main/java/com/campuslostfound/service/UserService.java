package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.common.PageResult;
import com.campuslostfound.dto.AdminUserCreateRequest;
import com.campuslostfound.dto.AdminUserUpdateRequest;
import com.campuslostfound.dto.ChangePasswordRequest;
import com.campuslostfound.dto.UpdateProfileRequest;
import com.campuslostfound.dto.UserProfileResponse;
import com.campuslostfound.entity.User;
import com.campuslostfound.enums.UserRole;
import com.campuslostfound.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户个人信息及管理端用户管理。
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserProfileResponse getProfile(Long userId) {
        return UserProfileResponse.from(requireUser(userId));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        requireUser(userId);
        userMapper.updateProfile(userId, request.getRealName().trim(), normalize(request.getPhone()),
                normalize(request.getGender()), normalize(request.getGrade()),
                normalize(request.getMajor()), normalize(request.getClassName()), normalize(request.getStudentNo()));
        return UserProfileResponse.from(requireUser(userId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = requireUser(userId);
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        userMapper.updatePassword(userId, passwordEncoder.encode(request.getNewPassword()));
    }

    public PageResult<UserProfileResponse> searchUsers(String keyword, UserRole role, Integer status,
                                                       int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = userMapper.countSearch(kw, role, status);
        int offset = (safePage - 1) * safeSize;
        List<UserProfileResponse> records = total == 0 ? List.of()
                : userMapper.search(kw, role, status, offset, safeSize).stream()
                .map(UserProfileResponse::from)
                .toList();
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserProfileResponse createUser(AdminUserCreateRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.findByUsername(username) != null) {
            throw BusinessException.conflict("用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName().trim());
        user.setPhone(normalize(request.getPhone()));
        user.setGender(normalize(request.getGender()));
        user.setGrade(normalize(request.getGrade()));
        user.setMajor(normalize(request.getMajor()));
        user.setClassName(normalize(request.getClassName()));
        user.setStudentNo(normalize(request.getStudentNo()));
        user.setRole(request.getRole());
        user.setStatus(request.getStatus());
        userMapper.insert(user);
        return UserProfileResponse.from(requireUser(user.getId()));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserProfileResponse updateUser(Long actorId, Long targetId, AdminUserUpdateRequest request) {
        User target = requireUser(targetId);
        boolean self = actorId.equals(targetId);
        if (self && (!target.getRole().equals(request.getRole())
                || !target.getStatus().equals(request.getStatus()))) {
            throw BusinessException.badRequest("不能修改当前登录账号自己的角色或状态");
        }
        boolean wasEnabledAdmin = target.getRole() == UserRole.ADMIN && Integer.valueOf(1).equals(target.getStatus());
        boolean willEnabledAdmin = request.getRole() == UserRole.ADMIN && Integer.valueOf(1).equals(request.getStatus());
        if (wasEnabledAdmin && !willEnabledAdmin && userMapper.countEnabledAdmins() <= 1) {
            throw BusinessException.badRequest("系统至少需要保留一名启用状态的管理员");
        }
        target.setRealName(request.getRealName().trim());
        target.setPhone(normalize(request.getPhone()));
        target.setGender(normalize(request.getGender()));
        target.setGrade(normalize(request.getGrade()));
        target.setMajor(normalize(request.getMajor()));
        target.setClassName(normalize(request.getClassName()));
        target.setStudentNo(normalize(request.getStudentNo()));
        target.setRole(request.getRole());
        target.setStatus(request.getStatus());
        userMapper.updateByAdmin(target);
        return UserProfileResponse.from(requireUser(targetId));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserProfileResponse updateStatus(Long actorId, Long targetId, Integer status) {
        User target = requireUser(targetId);
        if (actorId.equals(targetId)) {
            throw BusinessException.badRequest("不能启用或禁用当前登录账号");
        }
        if (target.getRole() == UserRole.ADMIN && Integer.valueOf(0).equals(status)
                && Integer.valueOf(1).equals(target.getStatus()) && userMapper.countEnabledAdmins() <= 1) {
            throw BusinessException.badRequest("系统至少需要保留一名启用状态的管理员");
        }
        userMapper.updateStatus(targetId, status);
        return UserProfileResponse.from(requireUser(targetId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long targetId, String newPassword) {
        requireUser(targetId);
        userMapper.resetPassword(targetId, passwordEncoder.encode(newPassword));
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long actorId, Long targetId) {
        User target = requireUser(targetId);
        if (actorId.equals(targetId)) {
            throw BusinessException.badRequest("不能删除当前登录账号");
        }
        if (target.getRole() == UserRole.ADMIN && Integer.valueOf(1).equals(target.getStatus())
                && userMapper.countEnabledAdmins() <= 1) {
            throw BusinessException.badRequest("系统至少需要保留一名启用状态的管理员");
        }
        if (userMapper.countPostsByPublisher(targetId) > 0 || userMapper.countClaimsByUser(targetId) > 0) {
            throw BusinessException.conflict("该用户存在发布信息或认领记录，无法删除，可先禁用账号");
        }
        userMapper.deleteNotificationsByUser(targetId);
        userMapper.deleteById(targetId);
    }

    private User requireUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
