package com.trainticket.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 接口集成测试基类：使用真实 MySQL 测试库 se_train_ticket_test 与完整 Spring 上下文，通过 MockMvc 发起 HTTP 请求。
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
    protected static final String DEMO_USERNAME = "demo";
    protected static final String DEMO_PHONE = "13812345678";

    protected MvcResult doGet(String url, String token) throws Exception {
        return perform(MockMvcRequestBuilders.get(url), token);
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
        if (body == null || body.isBlank()) {
            return objectMapper.nullNode();
        }
        return objectMapper.readTree(body);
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
        assertEquals(200, status(result), "登录失败: " + responseText(result));
        return data(result).path("token").asText();
    }

    protected String adminToken() throws Exception {
        return login(ADMIN_USERNAME, ADMIN_PASSWORD);
    }

    protected String demoToken() throws Exception {
        return login(DEMO_USERNAME, USER_PASSWORD);
    }

    protected long demoUserId() {
        Long id = jdbcTemplate.queryForObject("SELECT id FROM sys_user WHERE username = ?", Long.class, DEMO_USERNAME);
        return id == null ? 0L : id;
    }

    /**
     * 注册一个带随机后缀的普通用户并返回令牌。
     */
    protected String registerRandomUser(String prefix) throws Exception {
        String username = prefix + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        Map<String, Object> body = new HashMap<>();
        body.put("username", username);
        body.put("password", "Test@1234");
        body.put("realName", "测试用户" + username.substring(username.length() - 4));
        MvcResult result = doPost("/api/auth/register", null, body);
        assertEquals(200, status(result), "注册失败: " + responseText(result));
        return data(result).path("token").asText();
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

    protected String datePlus(int days) {
        return LocalDate.now().plusDays(days).toString();
    }

    /**
     * 查询种子数据中指定车次、指定偏移日期的发车计划ID。
     */
    protected long seedScheduleId(String trainNo, int plusDays) {
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM train_schedule WHERE train_no = ? AND DATE(depart_datetime) = ? ORDER BY id LIMIT 1",
                Long.class, trainNo, Date.valueOf(LocalDate.now().plusDays(plusDays)));
        return id == null ? 0L : id;
    }

    protected JsonNode scheduleDetail(long scheduleId) throws Exception {
        MvcResult result = doGet("/api/tickets/schedules/" + scheduleId, null);
        assertEquals(200, status(result), "查询发车计划详情失败: " + responseText(result));
        return data(result);
    }

    protected JsonNode inventoryOf(JsonNode schedule, String seatType) {
        for (JsonNode inventory : schedule.path("inventories")) {
            if (seatType.equals(inventory.path("seatType").asText())) {
                return inventory;
            }
        }
        throw new IllegalArgumentException("未找到席别: " + seatType);
    }

    protected int availableStock(long inventoryId) {
        Integer value = jdbcTemplate.queryForObject(
                "SELECT available_stock FROM ticket_inventory WHERE id = ?", Integer.class, inventoryId);
        return value == null ? -1 : value;
    }

    protected int totalStock(long inventoryId) {
        Integer value = jdbcTemplate.queryForObject(
                "SELECT total_stock FROM ticket_inventory WHERE id = ?", Integer.class, inventoryId);
        return value == null ? -1 : value;
    }

    protected String orderStatus(long orderId) {
        return jdbcTemplate.queryForObject("SELECT status FROM ticket_order WHERE id = ?", String.class, orderId);
    }

    protected Map<String, Object> passenger(String name, String idCard) {
        Map<String, Object> passenger = new HashMap<>();
        passenger.put("passengerName", name);
        passenger.put("idCard", idCard);
        return passenger;
    }

    protected List<Map<String, Object>> defaultPassengers() {
        return new ArrayList<>(List.of(passenger("张小明", "330102199005061234")));
    }

    protected Map<String, Object> orderBody(long scheduleId, long inventoryId, String contactPhone,
                                            List<Map<String, Object>> passengers) {
        Map<String, Object> body = new HashMap<>();
        body.put("scheduleId", scheduleId);
        body.put("inventoryId", inventoryId);
        body.put("contactPhone", contactPhone);
        body.put("passengers", passengers);
        return body;
    }

    protected MvcResult createOrder(String token, long scheduleId, long inventoryId,
                                    List<Map<String, Object>> passengers, String phone) throws Exception {
        return doPost("/api/orders", token, orderBody(scheduleId, inventoryId, phone, passengers));
    }

    /**
     * 通过管理端接口创建一趟测试专用列车（仅二等座）并生成一个发车计划，用于隔离并发/库存测试数据。
     */
    protected ObjectNode createDedicatedSchedule(String adminToken, String trainPrefix, int stock,
                                                 BigDecimal price, int plusDays) throws Exception {
        long trainId = 0;
        for (int attempt = 0; attempt < 5; attempt++) {
            String trainNo = trainPrefix + String.format("%07d", ThreadLocalRandom.current().nextInt(10_000_000));
            Map<String, Object> seat = new HashMap<>();
            seat.put("seatType", "SECOND_CLASS");
            seat.put("price", price);
            seat.put("defaultStock", stock);
            Map<String, Object> trainBody = new HashMap<>();
            trainBody.put("trainNo", trainNo);
            trainBody.put("trainType", "HIGH_SPEED");
            trainBody.put("startStationId", 1);
            trainBody.put("endStationId", 2);
            trainBody.put("departTime", "10:00:00");
            trainBody.put("arriveTime", "12:00:00");
            trainBody.put("arriveDayOffset", 0);
            trainBody.put("status", 1);
            trainBody.put("seats", List.of(seat));
            MvcResult trainResult = doPost("/api/admin/trains", adminToken, trainBody);
            if (status(trainResult) == 200) {
                trainId = data(trainResult).path("id").asLong();
                break;
            }
            if (status(trainResult) != 409) {
                throw new IllegalStateException("创建测试列车失败: " + responseText(trainResult));
            }
        }
        if (trainId == 0) {
            throw new IllegalStateException("无法生成唯一的测试车次");
        }
        String scheduleDate = LocalDate.now().plusDays(plusDays).toString();
        MvcResult scheduleResult = doPost("/api/admin/schedules", adminToken,
                Map.of("trainId", trainId, "scheduleDate", scheduleDate));
        assertEquals(200, status(scheduleResult), "创建测试发车计划失败: " + responseText(scheduleResult));
        JsonNode schedule = data(scheduleResult);
        ObjectNode result = objectMapper.createObjectNode();
        result.put("trainId", trainId);
        result.put("trainNo", schedule.path("trainNo").asText());
        result.put("scheduleId", schedule.path("id").asLong());
        result.put("inventoryId", schedule.path("inventories").get(0).path("id").asLong());
        result.put("scheduleDate", scheduleDate);
        result.put("departDatetime", schedule.path("departDatetime").asText());
        return result;
    }

    protected Long orderIdOf(MvcResult createResult) throws Exception {
        assertEquals(200, status(createResult), "创建订单失败: " + responseText(createResult));
        return data(createResult).path("id").asLong();
    }
}
