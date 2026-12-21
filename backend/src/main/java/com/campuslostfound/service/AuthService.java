package com.campuslostfound.service;

import com.campuslostfound.common.BusinessException;
import com.campuslostfound.dto.LoginRequest;
import com.campuslostfound.dto.LoginResponse;
import com.campuslostfound.dto.RegisterRequest;
import com.campuslostfound.dto.UserProfileResponse;
import com.campuslostfound.entity.User;
import com.campuslostfound.enums.UserRole;
import com.campuslostfound.mapper.UserMapper;
import com.campuslostfound.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 注册、登录与令牌签发。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional(rollbackFor = Exception.class)
    public LoginResponse register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userMapper.findByUsername(username) != null) {
            throw BusinessException.conflict("用户名已存在，请更换后重试");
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
        user.setRole(UserRole.USER);
        user.setStatus(1);
        userMapper.insert(user);
        return buildLoginResponse(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public LoginResponse login(LoginRequest request) {
        User user = userMapper.findByUsername(request.getUsername().trim());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        if (!Integer.valueOf(1).equals(user.getStatus())) {
            throw BusinessException.forbidden("账号已被禁用，请联系管理员");
        }
        LocalDateTime now = LocalDateTime.now();
        userMapper.updateLoginTime(user.getId(), now);
        user.setLastLoginAt(now);
        return buildLoginResponse(user);
    }

    private LoginResponse buildLoginResponse(User user) {
        String token = jwtTokenProvider.generateToken(user);
        return new LoginResponse(token, "Bearer", jwtTokenProvider.getExpirationSeconds(),
                UserProfileResponse.from(user));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
