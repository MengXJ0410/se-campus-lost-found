package com.campuslostfound.unit;

import com.campuslostfound.entity.User;
import com.campuslostfound.enums.UserRole;
import com.campuslostfound.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JWT 令牌生成与校验单元测试（不启动 Spring 容器）。
 */
class JwtTokenProviderTest {

    private static final String SECRET = "unit-test-jwt-secret-key-with-at-least-thirty-two-bytes-0123456789";

    private JwtTokenProvider provider;
    private User user;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(SECRET, 60, "campus-lost-found-test");
        provider.init();
        user = new User();
        user.setId(42L);
        user.setUsername("tester");
        user.setRole(UserRole.USER);
    }

    @Test
    @DisplayName("生成的令牌应通过校验并能解析出用户ID")
    void shouldGenerateAndValidateToken() {
        String token = provider.generateToken(user);
        assertNotNull(token);
        assertTrue(provider.validateToken(token));
        assertEquals(42L, provider.getUserId(token));
        assertEquals(3600L, provider.getExpirationSeconds());
    }

    @Test
    @DisplayName("被篡改的令牌不应通过校验")
    void shouldRejectTamperedToken() {
        String token = provider.generateToken(user);
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("abc") ? "xyz" : "abc");
        assertFalse(provider.validateToken(tampered));
    }

    @Test
    @DisplayName("使用不同密钥签发的令牌不应通过校验")
    void shouldRejectTokenSignedWithAnotherKey() {
        JwtTokenProvider another = new JwtTokenProvider(
                "another-unit-test-secret-key-with-at-least-thirty-two-bytes-9876543210", 60, "campus-lost-found-test");
        another.init();
        String token = another.generateToken(user);
        assertFalse(provider.validateToken(token));
    }

    @Test
    @DisplayName("空令牌与格式错误令牌不应通过校验")
    void shouldRejectBlankOrMalformedToken() {
        assertFalse(provider.validateToken(""));
        assertFalse(provider.validateToken("not-a-jwt"));
    }

    @Test
    @DisplayName("密钥长度不足 32 字节时初始化应失败")
    void shouldRejectShortSecret() {
        JwtTokenProvider weak = new JwtTokenProvider("too-short-secret", 60, "campus-lost-found-test");
        IllegalStateException ex = assertThrows(IllegalStateException.class, weak::init);
        assertTrue(ex.getMessage().contains("JWT 密钥"));
    }
}
