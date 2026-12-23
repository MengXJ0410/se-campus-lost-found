package com.campuslostfound.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 接口集成测试基类：连接真实 MySQL 测试库 campus_lost_found_test，通过 MockMvc 走完整 Spring Security 过滤链。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    protected static final String USER_PASSWORD = "User@123";
    protected static final String ADMIN_USERNAME = "admin";
    protected static final String ADMIN_PASSWORD = "Admin@123";
    protected static final String DEMO_USERNAME = "1145141919810";
    protected static final String DEMO_PASSWORD = "123456";
    protected static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final Map<String, String> TEST_USER_NAMES = Map.of(
            "alice", "李思琪",
            "bobby", "王浩然",
            "charlie", "陈雨桐"
    );

    public record RegisteredUser(long id, String username, String token) {
    }

    protected MvcResult doGet(String url, String token) throws Exception {
        return perform(MockMvcRequestBuilders.get(url), token);
    }

    protected MvcResult doGet(String url, String token, Map<String, ?> params) throws Exception {
        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.get(url);
        if (params != null) {
            params.forEach((key, value) -> {
                if (value != null) {
                    builder.param(key, String.valueOf(value));
                }
            });
        }
        return perform(builder, token);
    }

    protected MvcResult doPost(String url, String token, Object body) throws Exception {
        return perform(MockMvcRequestBuilders.post(url), token, body);
    }

    protected MvcResult doPut(String url, String token, Object body) throws Exception {
        return perform(MockMvcRequestBuilders.put(url), token, body);
    }

    protected MvcResult doPatch(String url, String token, Object body) throws Exception {
        return perform(MockMvcRequestBuilders.patch(url), token, body);
    }

    protected MvcResult doDelete(String url, String token) throws Exception {
        return perform(MockMvcRequestBuilders.delete(url), token);
    }

    private MvcResult perform(MockHttpServletRequestBuilder builder, String token) throws Exception {
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(builder).andReturn();
    }

    private MvcResult perform(MockHttpServletRequestBuilder builder, String token, Object body) throws Exception {
        builder.contentType(MediaType.APPLICATION_JSON)
                .characterEncoding("UTF-8")
                .content(body == null ? "{}" : objectMapper.writeValueAsString(body));
        return perform(builder, token);
    }

    protected JsonNode json(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return body == null || body.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(body);
    }

    protected JsonNode data(MvcResult result) throws Exception {
        return json(result).path("data");
    }

    protected String responseText(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    protected int status(MvcResult result) {
        return result.getResponse().getStatus();
    }

    protected String errorMessage(MvcResult result) throws Exception {
        return json(result).path("message").asText();
    }

    protected String login(String username, String password) throws Exception {
        MvcResult result = doPost("/api/auth/login", null, Map.of("username", username, "password", password));
        if (status(result) != 200 && TEST_USER_NAMES.containsKey(username)) {
            Map<String, Object> register = new HashMap<>();
            register.put("username", username);
            register.put("password", password);
            register.put("realName", TEST_USER_NAMES.get(username));
            doPost("/api/auth/register", null, register);
            result = doPost("/api/auth/login", null, Map.of("username", username, "password", password));
        }
        assertEquals(200, status(result), "登录失败: " + responseText(result));
        return data(result).path("token").asText();
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_USERNAME, ADMIN_PASSWORD);
    }

    protected String demoToken() throws Exception {
        return login(DEMO_USERNAME, DEMO_PASSWORD);
    }

    protected String randomUsername(String prefix) {
        return prefix + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }

    protected String randomLetters(int length) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append((char) ('A' + ThreadLocalRandom.current().nextInt(26)));
        }
        return sb.toString();
    }

    protected RegisteredUser registerRandomUser(String prefix) throws Exception {
        String username = randomUsername(prefix);
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "Test@1234");
        body.put("realName", "测试同学" + username.substring(username.length() - 4));
        MvcResult result = doPost("/api/auth/register", null, body);
        assertEquals(200, status(result), "注册失败: " + responseText(result));
        JsonNode data = data(result);
        return new RegisteredUser(data.path("user").path("id").asLong(), username, data.path("token").asText());
    }

    protected String phoneFor(long userId) {
        return "139" + String.format("%08d", 10000000 + (userId % 10000000));
    }

    protected String eventTime(int hoursAgo) {
        return LocalDateTime.now().minusHours(hoursAgo).withNano(0).format(DATE_TIME);
    }

    protected Map<String, Object> postPayload(String postType, String title, long categoryId, long locationId,
                                              String description, String placeDetail, List<String> imageUrls) {
        Map<String, Object> body = new HashMap<>();
        body.put("postType", postType);
        body.put("title", title);
        body.put("categoryId", categoryId);
        body.put("locationId", locationId);
        body.put("placeDetail", placeDetail);
        body.put("eventTime", eventTime(2));
        body.put("description", description);
        body.put("imageUrls", imageUrls == null ? List.of() : imageUrls);
        return body;
    }

    protected Map<String, Object> defaultPostPayload(String title) {
        return postPayload("FOUND", title, 2, 1,
                "在图书馆一楼大厅捡到的测试物品，外观完好，请失主描述物品特征后提交认领申请。",
                "图书馆一楼大厅", List.of());
    }

    /**
     * 通过接口创建并审核通过一条信息，返回信息详情；用于为认领/并发测试提供隔离数据。
     */
    protected JsonNode createPublishedPost(String adminToken, String publisherToken, String title) throws Exception {
        MvcResult created = doPost("/api/posts", publisherToken, defaultPostPayload(title));
        assertEquals(200, status(created), "创建测试信息失败: " + responseText(created));
        long postId = data(created).path("id").asLong();
        MvcResult reviewed = doPost("/api/admin/posts/" + postId + "/review", adminToken,
                Map.of("approved", true));
        assertEquals(200, status(reviewed), "审核测试信息失败: " + responseText(reviewed));
        assertEquals("PUBLISHED", data(reviewed).path("status").asText());
        return data(reviewed);
    }

    protected MvcResult createClaim(String token, long postId, String proof, String contactPhone) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("postId", postId);
        body.put("proofDescription", proof);
        body.put("contactPhone", contactPhone);
        return doPost("/api/claims", token, body);
    }

    protected String defaultProof() {
        return "物品表面有一处细小划痕，内侧贴有姓名缩写贴纸，并附有购买时的说明书，请发布者核对。";
    }

    protected long createClaimAndGetId(String token, long postId, String proof, String phone) throws Exception {
        MvcResult result = createClaim(token, postId, proof, phone);
        assertEquals(200, status(result), "创建认领申请失败: " + responseText(result));
        return data(result).path("id").asLong();
    }

    protected long unreadCount(String token) throws Exception {
        MvcResult result = doGet("/api/notifications/unread-count", token);
        assertEquals(200, status(result), responseText(result));
        return data(result).path("unreadCount").asLong();
    }

    protected JsonNode latestNotification(String token) throws Exception {
        MvcResult result = doGet("/api/notifications?page=1&size=1", token);
        assertEquals(200, status(result), responseText(result));
        JsonNode records = data(result).path("records");
        return records.isEmpty() ? objectMapper.nullNode() : records.get(0);
    }

    protected String claimStatus(long claimId) {
        return jdbcTemplate.queryForObject("SELECT status FROM claim_application WHERE id = ?", String.class, claimId);
    }

    protected String postStatus(long postId) {
        return jdbcTemplate.queryForObject("SELECT status FROM item_post WHERE id = ?", String.class, postId);
    }

    protected List<String> claimStatusesOfPost(long postId) {
        return new ArrayList<>(jdbcTemplate.queryForList(
                "SELECT status FROM claim_application WHERE post_id = ? ORDER BY id", String.class, postId));
    }
}
