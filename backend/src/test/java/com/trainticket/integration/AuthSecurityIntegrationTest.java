package com.trainticket.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 认证、权限控制与管理端用户管理接口集成测试。
 */
class AuthSecurityIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("注册后自动签发令牌，可查询并修改个人资料，重复用户名返回 409")
    void registerLoginAndProfileFlow() throws Exception {
        String username = randomUsername("reg");
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "Test@1234");
        body.put("realName", "测试注册");
        body.put("phone", "13912345678");
        body.put("email", "reg@example.com");

        MvcResult register = doPost("/api/auth/register", null, body);
        assertEquals(200, status(register), responseText(register));
        JsonNode regData = data(register);
        String token = regData.path("token").asText();
        assertFalse(token.isBlank());
        assertEquals(username, regData.path("user").path("username").asText());
        assertEquals("USER", regData.path("user").path("role").asText());

        MvcResult me = doGet("/api/users/me", token);
        assertEquals(200, status(me));
        assertEquals("测试注册", data(me).path("realName").asText());
        assertEquals("reg@example.com", data(me).path("email").asText());

        Map<String, Object> update = new HashMap<>();
        update.put("realName", "测试注册改");
        update.put("phone", "13912345679");
        update.put("email", "reg2@example.com");
        MvcResult updated = doPut("/api/users/me", token, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("测试注册改", data(updated).path("realName").asText());
        assertEquals("reg2@example.com", data(updated).path("email").asText());

        MvcResult duplicate = doPost("/api/auth/register", null, body);
        assertEquals(409, status(duplicate));
        assertTrue(errorMessage(duplicate).contains("用户名已存在"));

        Map<String, Object> weak = new HashMap<>();
        weak.put("username", randomUsername("weak"));
        weak.put("password", "123456");
        weak.put("realName", "弱密码");
        MvcResult weakResult = doPost("/api/auth/register", null, weak);
        assertEquals(400, status(weakResult));

        Map<String, Object> wrongPassword = Map.of("username", username, "password", "Wrong@1234");
        assertEquals(401, status(doPost("/api/auth/login", null, wrongPassword)));
        assertEquals(200, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "Test@1234"))));
    }

    @Test
    @DisplayName("被禁用的用户无法登录，已签发令牌也立即失效")
    void disabledUserShouldBeRejected() throws Exception {
        String username = randomUsername("dis");
        MvcResult register = doPost("/api/auth/register", null,
                Map.of("username", username, "password", "Test@1234", "realName", "禁用测试"));
        assertEquals(200, status(register));
        String userToken = data(register).path("token").asText();
        long userId = data(register).path("user").path("id").asLong();

        String admin = adminToken();
        MvcResult disabled = doPatch("/api/admin/users/" + userId + "/status", admin, Map.of("status", 0));
        assertEquals(200, status(disabled), responseText(disabled));
        assertEquals(0, data(disabled).path("status").asInt());

        MvcResult login = doPost("/api/auth/login", null, Map.of("username", username, "password", "Test@1234"));
        assertEquals(403, status(login));
        assertTrue(errorMessage(login).contains("禁用"));

        MvcResult me = doGet("/api/users/me", userToken);
        assertEquals(401, status(me), "禁用用户的旧令牌应立即失效");
    }

    @Test
    @DisplayName("接口权限：未登录 401、普通用户访问管理端 403、管理员可访问")
    void authorizationRules() throws Exception {
        String user = demoToken();
        String admin = adminToken();

        assertEquals(401, status(doGet("/api/users/me", null)));
        assertEquals(401, status(doGet("/api/users/me", "invalid.token.value")));
        assertEquals(401, status(doGet("/api/admin/users", null)));
        assertEquals(401, status(doGet("/api/orders", null)));

        assertEquals(403, status(doGet("/api/admin/users", user)));
        assertEquals(403, status(doPost("/api/admin/stations", user,
                Map.of("code", "ZZZ", "name", "测试站", "city", "测试", "province", "测试", "status", 1))));
        assertEquals(403, status(doGet("/api/admin/dashboard", user)));

        assertEquals(200, status(doGet("/api/admin/users", admin)));
        assertEquals(200, status(doGet("/api/admin/dashboard", admin)));
        assertEquals(200, status(doGet("/api/stations", null)));
        assertEquals(200, status(doGet("/api/tickets/search?fromStationId=1&toStationId=2&date=" + datePlus(1), null)));
        assertEquals(200, status(doGet("/api/users/me", user)));
    }

    @Test
    @DisplayName("管理端用户管理：新增、编辑、重置密码、禁用与自我保护")
    void adminUserManagement() throws Exception {
        String admin = adminToken();
        String username = randomUsername("mg");

        Map<String, Object> create = new HashMap<>();
        create.put("username", username);
        create.put("password", "Init@1234");
        create.put("realName", "管理创建");
        create.put("phone", "13512345678");
        create.put("email", "created@example.com");
        create.put("role", "USER");
        create.put("status", 1);
        MvcResult created = doPost("/api/admin/users", admin, create);
        assertEquals(200, status(created), responseText(created));
        long id = data(created).path("id").asLong();
        assertFalse(data(created).has("password"), "用户响应不得暴露密码字段");

        MvcResult duplicate = doPost("/api/admin/users", admin, create);
        assertEquals(409, status(duplicate));

        Map<String, Object> update = new HashMap<>();
        update.put("realName", "管理更新");
        update.put("phone", "13512345679");
        update.put("email", "updated@example.com");
        update.put("role", "USER");
        update.put("status", 1);
        MvcResult updated = doPut("/api/admin/users/" + id, admin, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("管理更新", data(updated).path("realName").asText());

        MvcResult reset = doPost("/api/admin/users/" + id + "/reset-password", admin,
                Map.of("newPassword", "NewPwd@5678"));
        assertEquals(200, status(reset), responseText(reset));
        assertEquals(401, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "Init@1234"))));
        assertEquals(200, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "NewPwd@5678"))));

        assertEquals(200, status(doPatch("/api/admin/users/" + id + "/status", admin, Map.of("status", 0))));
        assertEquals(403, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "NewPwd@5678"))));

        // 当前登录管理员不能禁用自己或修改自己的角色
        long adminId = data(doGet("/api/users/me", admin)).path("id").asLong();
        MvcResult selfDisable = doPatch("/api/admin/users/" + adminId + "/status", admin, Map.of("status", 0));
        assertEquals(400, status(selfDisable));
        assertTrue(errorMessage(selfDisable).contains("当前登录账号"));

        Map<String, Object> selfUpdate = new HashMap<>();
        selfUpdate.put("realName", "系统管理员");
        selfUpdate.put("role", "USER");
        selfUpdate.put("status", 1);
        MvcResult selfRole = doPut("/api/admin/users/" + adminId, admin, selfUpdate);
        assertEquals(400, status(selfRole));
        assertTrue(errorMessage(selfRole).contains("自己的角色或状态"));

        MvcResult search = doGet("/api/admin/users?keyword=" + username, admin);
        assertEquals(200, status(search));
        assertEquals(1, data(search).path("total").asInt());
    }

    @Test
    @DisplayName("修改密码需校验原密码，修改后旧密码失效")
    void changePasswordFlow() throws Exception {
        String username = randomUsername("pwd");
        MvcResult register = doPost("/api/auth/register", null,
                Map.of("username", username, "password", "Test@1234", "realName", "改密测试"));
        String token = data(register).path("token").asText();

        MvcResult wrongOld = doPut("/api/users/me/password", token,
                Map.of("oldPassword", "Wrong@1234", "newPassword", "NewPwd@5678"));
        assertEquals(400, status(wrongOld));

        MvcResult changed = doPut("/api/users/me/password", token,
                Map.of("oldPassword", "Test@1234", "newPassword", "NewPwd@5678"));
        assertEquals(200, status(changed), responseText(changed));

        assertEquals(401, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "Test@1234"))));
        assertEquals(200, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "NewPwd@5678"))));
    }
}
