package com.campuslostfound.integration;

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
 * 认证、权限控制、示例账号与管理端用户管理接口集成测试。
 */
class AuthSecurityIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("示例账号孟鑫杰使用指定账号密码登录，个人资料包含学籍信息且无邮箱字段")
    void seedAccountProfileShouldMatchRequirement() throws Exception {
        String token = demoToken();
        MvcResult me = doGet("/api/users/me", token);
        assertEquals(200, status(me), responseText(me));
        JsonNode data = data(me);
        assertEquals("1145141919810", data.path("username").asText());
        assertEquals("孟鑫杰", data.path("realName").asText());
        assertEquals("男", data.path("gender").asText());
        assertEquals("大三", data.path("grade").asText());
        assertEquals("计算机科学与技术", data.path("major").asText());
        assertEquals("4班", data.path("className").asText());
        assertEquals("2400303409", data.path("studentNo").asText());
        assertEquals("USER", data.path("role").asText());
        assertFalse(data.has("email"), "用户资料不应包含邮箱字段");

        assertEquals(401, status(doPost("/api/auth/login", null,
                Map.of("username", DEMO_USERNAME, "password", "wrong-password"))));
        assertEquals(401, status(doPost("/api/auth/login", null,
                Map.of("username", DEMO_USERNAME, "password", "User@123"))));
    }

    @Test
    @DisplayName("注册自动登录、资料修改、重复用户名与弱密码、密码修改流程")
    void registerProfileAndPasswordFlow() throws Exception {
        String username = randomUsername("reg");
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "Test@1234");
        body.put("realName", "测试注册");
        body.put("phone", "13912345678");
        body.put("gender", "女");
        body.put("grade", "大二");
        body.put("major", "软件工程");
        body.put("className", "1班");
        body.put("studentNo", "2400999901");
        MvcResult register = doPost("/api/auth/register", null, body);
        assertEquals(200, status(register), responseText(register));
        String token = data(register).path("token").asText();
        assertEquals("软件工程", data(register).path("user").path("major").asText());

        MvcResult me = doGet("/api/users/me", token);
        assertEquals(200, status(me));
        assertEquals("2400999901", data(me).path("studentNo").asText());
        assertFalse(data(me).has("email"));

        Map<String, Object> update = new HashMap<>();
        update.put("realName", "测试注册改");
        update.put("phone", "13912345679");
        update.put("gender", "保密");
        update.put("grade", "大三");
        update.put("major", "计算机科学与技术");
        update.put("className", "4班");
        update.put("studentNo", "2400303409");
        MvcResult updated = doPut("/api/users/me", token, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("测试注册改", data(updated).path("realName").asText());
        assertEquals("计算机科学与技术", data(updated).path("major").asText());
        assertEquals("4班", data(updated).path("className").asText());

        assertEquals(409, status(doPost("/api/auth/register", null, body)));

        Map<String, Object> weak = new HashMap<>();
        weak.put("username", randomUsername("weak"));
        weak.put("password", "123456");
        weak.put("realName", "弱密码");
        assertEquals(400, status(doPost("/api/auth/register", null, weak)), "注册密码仍要求同时包含字母与数字");

        MvcResult wrongOld = doPut("/api/users/me/password", token,
                Map.of("oldPassword", "Wrong@1234", "newPassword", "NewPwd@5678"));
        assertEquals(400, status(wrongOld));
        assertEquals(200, status(doPut("/api/users/me/password", token,
                Map.of("oldPassword", "Test@1234", "newPassword", "NewPwd@5678"))));
        assertEquals(401, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "Test@1234"))));
        assertEquals(200, status(doPost("/api/auth/login", null,
                Map.of("username", username, "password", "NewPwd@5678"))));
    }

    @Test
    @DisplayName("被禁用用户无法登录，已签发令牌立即失效")
    void disabledUserShouldBeRejected() throws Exception {
        RegisteredUser user = registerRandomUser("dis");
        String admin = adminToken();
        assertEquals(200, status(doPatch("/api/admin/users/" + user.id() + "/status", admin, Map.of("status", 0))));
        MvcResult login = doPost("/api/auth/login", null,
                Map.of("username", user.username(), "password", "Test@1234"));
        assertEquals(403, status(login));
        assertTrue(errorMessage(login).contains("禁用"));
        assertEquals(401, status(doGet("/api/users/me", user.token())));
    }

    @Test
    @DisplayName("接口权限：未登录 401、普通用户访问管理端 403、管理员 200、公开接口免登录")
    void authorizationRules() throws Exception {
        String user = demoToken();
        String admin = adminToken();
        assertEquals(401, status(doGet("/api/users/me", null)));
        assertEquals(401, status(doGet("/api/claims", null)));
        assertEquals(401, status(doPost("/api/posts", null, defaultPostPayload("未登录发布"))));
        assertEquals(403, status(doGet("/api/admin/users", user)));
        assertEquals(403, status(doGet("/api/admin/dashboard", user)));
        assertEquals(403, status(doDelete("/api/admin/categories/1", user)));
        assertEquals(200, status(doGet("/api/admin/users", admin)));
        assertEquals(200, status(doGet("/api/posts?size=1", null)));
        assertEquals(200, status(doGet("/api/categories", null)));
        assertEquals(200, status(doGet("/api/locations", null)));
        assertEquals(200, status(doGet("/api/locations/hot", null)));
        assertEquals(401, status(doGet("/api/users/me", "invalid.token.value")));
    }

    @Test
    @DisplayName("管理端用户管理：新增、编辑、重置密码、禁用与管理员自我保护")
    void adminUserManagement() throws Exception {
        String admin = adminToken();
        String username = randomUsername("mg");
        Map<String, Object> create = new HashMap<>();
        create.put("username", username);
        create.put("password", "Init@1234");
        create.put("realName", "管理创建");
        create.put("phone", "13512345678");
        create.put("gender", "男");
        create.put("grade", "大三");
        create.put("major", "计算机科学与技术");
        create.put("className", "4班");
        create.put("studentNo", "2400888801");
        create.put("role", "USER");
        create.put("status", 1);
        MvcResult created = doPost("/api/admin/users", admin, create);
        assertEquals(200, status(created), responseText(created));
        long id = data(created).path("id").asLong();
        assertFalse(data(created).has("password"));
        assertFalse(data(created).has("email"));
        assertEquals("2400888801", data(created).path("studentNo").asText());
        assertEquals(409, status(doPost("/api/admin/users", admin, create)));

        Map<String, Object> update = new HashMap<>(create);
        update.remove("username");
        update.remove("password");
        update.put("realName", "管理更新");
        update.put("className", "1班");
        MvcResult updated = doPut("/api/admin/users/" + id, admin, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("管理更新", data(updated).path("realName").asText());
        assertEquals("1班", data(updated).path("className").asText());

        assertEquals(200, status(doPost("/api/admin/users/" + id + "/reset-password", admin, Map.of("newPassword", "NewPwd@5678"))));
        assertEquals(401, status(doPost("/api/auth/login", null, Map.of("username", username, "password", "Init@1234"))));
        assertEquals(200, status(doPost("/api/auth/login", null, Map.of("username", username, "password", "NewPwd@5678"))));
        assertEquals(200, status(doPatch("/api/admin/users/" + id + "/status", admin, Map.of("status", 0))));
        assertEquals(403, status(doPost("/api/auth/login", null, Map.of("username", username, "password", "NewPwd@5678"))));

        long adminId = data(doGet("/api/users/me", admin)).path("id").asLong();
        MvcResult selfDisable = doPatch("/api/admin/users/" + adminId + "/status", admin, Map.of("status", 0));
        assertEquals(400, status(selfDisable));
        assertTrue(errorMessage(selfDisable).contains("当前登录账号"));
        Map<String, Object> selfUpdate = new HashMap<>();
        selfUpdate.put("realName", "系统管理员");
        selfUpdate.put("role", "USER");
        selfUpdate.put("status", 1);
        assertEquals(400, status(doPut("/api/admin/users/" + adminId, admin, selfUpdate)));
        MvcResult search = doGet("/api/admin/users?keyword=" + username, admin);
        assertEquals(1, data(search).path("total").asInt());

        // 删除账号：不能删除当前登录账号，无业务数据的普通用户可以删除
        assertEquals(400, status(doDelete("/api/admin/users/" + adminId, admin)));
        assertTrue(errorMessage(doDelete("/api/admin/users/" + adminId, admin)).contains("当前登录账号"));
        MvcResult deleted = doDelete("/api/admin/users/" + id, admin);
        assertEquals(200, status(deleted), responseText(deleted));
        assertEquals(0, data(doGet("/api/admin/users?keyword=" + username, admin)).path("total").asInt());
        assertEquals(404, status(doDelete("/api/admin/users/" + id, admin)));
    }
}
