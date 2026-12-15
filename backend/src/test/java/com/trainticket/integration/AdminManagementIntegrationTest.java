package com.trainticket.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 管理端车站、列车、发车计划、票价库存与统计看板接口集成测试。
 */
class AdminManagementIntegrationTest extends IntegrationTestSupport {

    private Map<String, Object> trainPayload(String trainNo, long startStationId, long endStationId,
                                             String departTime, String arriveTime, int arriveDayOffset,
                                             List<Map<String, Object>> seats) {
        Map<String, Object> body = new HashMap<>();
        body.put("trainNo", trainNo);
        body.put("trainType", "HIGH_SPEED");
        body.put("startStationId", startStationId);
        body.put("endStationId", endStationId);
        body.put("departTime", departTime);
        body.put("arriveTime", arriveTime);
        body.put("arriveDayOffset", arriveDayOffset);
        body.put("status", 1);
        body.put("seats", seats);
        return body;
    }

    private Map<String, Object> seat(String type, String price, int stock) {
        Map<String, Object> seat = new HashMap<>();
        seat.put("seatType", type);
        seat.put("price", new BigDecimal(price));
        seat.put("defaultStock", stock);
        return seat;
    }

    private boolean containsTrain(JsonNode records, String trainNo) {
        for (JsonNode record : records) {
            if (trainNo.equals(record.path("trainNo").asText())) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("车站管理：新增、唯一性校验、编辑、删除及被引用保护")
    void stationCrudAndDeleteProtection() throws Exception {
        String admin = adminToken();
        String code = randomLetters(3);
        String name = "测试站" + randomUsername("");

        Map<String, Object> create = new HashMap<>();
        create.put("code", code);
        create.put("name", name);
        create.put("city", "测试城");
        create.put("province", "测试省");
        create.put("status", 1);
        MvcResult created = doPost("/api/admin/stations", admin, create);
        assertEquals(200, status(created), responseText(created));
        long id = data(created).path("id").asLong();
        assertEquals(code, data(created).path("code").asText());
        assertEquals(name, data(created).path("name").asText());

        // 唯一性校验（代码大小写归一化后冲突）
        Map<String, Object> dupCode = new HashMap<>(create);
        dupCode.put("code", code.toLowerCase());
        dupCode.put("name", name + "X");
        assertEquals(409, status(doPost("/api/admin/stations", admin, dupCode)));

        Map<String, Object> dupName = new HashMap<>(create);
        dupName.put("code", randomLetters(3));
        assertEquals(409, status(doPost("/api/admin/stations", admin, dupName)));

        Map<String, Object> invalidCode = new HashMap<>(create);
        invalidCode.put("code", "1");
        invalidCode.put("name", name + "Y");
        assertEquals(400, status(doPost("/api/admin/stations", admin, invalidCode)));

        Map<String, Object> update = new HashMap<>();
        update.put("code", code);
        update.put("name", name);
        update.put("city", "更新城");
        update.put("province", "更新省");
        update.put("status", 0);
        MvcResult updated = doPut("/api/admin/stations/" + id, admin, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("更新城", data(updated).path("city").asText());
        assertEquals(0, data(updated).path("status").asInt());

        MvcResult search = doGet("/api/admin/stations?keyword=" + name, admin);
        assertEquals(200, status(search));
        assertEquals(1, data(search).path("total").asInt());

        MvcResult deleted = doDelete("/api/admin/stations/" + id, admin);
        assertEquals(200, status(deleted), responseText(deleted));
        MvcResult afterDelete = doGet("/api/admin/stations?keyword=" + name, admin);
        assertEquals(0, data(afterDelete).path("total").asInt());

        // 被列车/发车计划引用的种子车站（北京南 id=1）不可删除
        MvcResult referenced = doDelete("/api/admin/stations/1", admin);
        assertEquals(409, status(referenced));
        assertTrue(errorMessage(referenced).contains("引用"));
    }

    @Test
    @DisplayName("列车与发车计划：校验规则、模板复制、停售/恢复/停运状态控制及删除保护")
    void trainAndScheduleManagement() throws Exception {
        String admin = adminToken();
        String demo = demoToken();
        String trainNo = "LT" + randomUsername("");
        List<Map<String, Object>> seats = List.of(seat("FIRST_CLASS", "200.00", 10), seat("SECOND_CLASS", "100.00", 50));

        MvcResult createdTrain = doPost("/api/admin/trains", admin,
                trainPayload(trainNo, 1, 2, "08:00:00", "10:30:00", 0, seats));
        assertEquals(200, status(createdTrain), responseText(createdTrain));
        JsonNode train = data(createdTrain);
        long trainId = train.path("id").asLong();
        assertEquals(150, train.path("durationMinutes").asInt());
        assertEquals("北京南", train.path("startStationName").asText());
        assertEquals(2, train.path("seats").size());

        // 校验规则
        assertEquals(409, status(doPost("/api/admin/trains", admin,
                trainPayload(trainNo, 1, 2, "08:00:00", "10:30:00", 0, seats))), "车次应唯一");
        assertEquals(400, status(doPost("/api/admin/trains", admin,
                trainPayload("LT" + randomUsername(""), 1, 1, "08:00:00", "10:30:00", 0, seats))), "始发终到站不能相同");
        assertEquals(400, status(doPost("/api/admin/trains", admin,
                trainPayload("LT" + randomUsername(""), 1, 2, "12:00:00", "11:00:00", 0, seats))), "到达时间必须晚于出发时间");
        List<Map<String, Object>> dupSeats = List.of(seat("SECOND_CLASS", "100.00", 10), seat("SECOND_CLASS", "120.00", 20));
        MvcResult dupSeatResult = doPost("/api/admin/trains", admin,
                trainPayload("LT" + randomUsername(""), 1, 2, "08:00:00", "10:30:00", 0, dupSeats));
        assertEquals(400, status(dupSeatResult));
        assertTrue(errorMessage(dupSeatResult).contains("席别不能重复"));

        // 创建发车计划：日期取 +20 天，避免与种子数据冲突
        String scheduleDate = datePlus(20);
        MvcResult createdSchedule = doPost("/api/admin/schedules", admin,
                Map.of("trainId", trainId, "scheduleDate", scheduleDate));
        assertEquals(200, status(createdSchedule), responseText(createdSchedule));
        JsonNode schedule = data(createdSchedule);
        long scheduleId = schedule.path("id").asLong();
        assertEquals("OPEN", schedule.path("status").asText());
        assertEquals(trainNo, schedule.path("trainNo").asText());
        assertEquals(2, schedule.path("inventories").size());
        assertTrue(schedule.path("bookable").asBoolean());
        JsonNode second = inventoryOf(schedule, "SECOND_CLASS");
        assertEquals(0, new BigDecimal("100.00").compareTo(new BigDecimal(second.path("price").asText())));
        assertEquals(50, second.path("availableStock").asInt());
        assertEquals(50, second.path("totalStock").asInt());

        // 重复计划与过去日期
        assertEquals(409, status(doPost("/api/admin/schedules", admin,
                Map.of("trainId", trainId, "scheduleDate", scheduleDate))));
        MvcResult pastSchedule = doPost("/api/admin/schedules", admin,
                Map.of("trainId", trainId, "scheduleDate", LocalDate.now().minusDays(1).toString()));
        assertEquals(400, status(pastSchedule));

        // 用户端可见并可预订
        String searchUrl = "/api/tickets/search?fromStationId=1&toStationId=2&date=" + scheduleDate;
        MvcResult beforeSuspend = doGet(searchUrl, null);
        assertTrue(containsTrain(data(beforeSuspend).path("records"), trainNo));

        // 停售 -> 用户端不可见、详情不可预订；恢复 -> 可见
        MvcResult suspended = doPatch("/api/admin/schedules/" + scheduleId + "/status", admin, Map.of("status", "SUSPENDED"));
        assertEquals(200, status(suspended), responseText(suspended));
        assertFalse(data(suspended).path("bookable").asBoolean());
        assertFalse(containsTrain(data(doGet(searchUrl, null)).path("records"), trainNo));
        assertEquals(400, status(createOrder(demo, scheduleId, second.path("id").asLong(), defaultPassengers(), DEMO_PHONE)),
                "停售计划不可下单");

        MvcResult reopened = doPatch("/api/admin/schedules/" + scheduleId + "/status", admin, Map.of("status", "OPEN"));
        assertEquals(200, status(reopened), responseText(reopened));
        assertTrue(data(reopened).path("bookable").asBoolean());
        assertTrue(containsTrain(data(doGet(searchUrl, null)).path("records"), trainNo));

        // 下单并支付：存在有效订单时禁止停运
        long inventoryId = second.path("id").asLong();
        long orderId = orderIdOf(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        assertEquals(200, status(doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "ALIPAY"))));

        MvcResult cancelBlocked = doPatch("/api/admin/schedules/" + scheduleId + "/status", admin, Map.of("status", "CANCELLED"));
        assertEquals(409, status(cancelBlocked));
        assertTrue(errorMessage(cancelBlocked).contains("订单"));

        // 用户退票后再停运
        MvcResult refund = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "计划停运前退票"));
        assertEquals(200, status(refund), responseText(refund));
        MvcResult cancelled = doPatch("/api/admin/schedules/" + scheduleId + "/status", admin, Map.of("status", "CANCELLED"));
        assertEquals(200, status(cancelled), responseText(cancelled));
        assertEquals("CANCELLED", data(cancelled).path("status").asText());
        assertFalse(data(cancelled).path("bookable").asBoolean());

        assertEquals(400, status(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE)),
                "停运计划不可下单");
        MvcResult updateCancelledInventory = doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId,
                admin, Map.of("price", 120, "totalStock", 60));
        assertEquals(400, status(updateCancelledInventory), "停运计划不能调整库存");

        // 已有订单的计划不可删除；已有计划的列车不可删除
        assertEquals(409, status(doDelete("/api/admin/schedules/" + scheduleId, admin)));
        assertEquals(409, status(doDelete("/api/admin/trains/" + trainId, admin)));

        // 停用列车后不能新建计划；重新启用后可创建
        assertEquals(200, status(doPatch("/api/admin/trains/" + trainId + "/status", admin, Map.of("status", 0))));
        MvcResult disabledSchedule = doPost("/api/admin/schedules", admin,
                Map.of("trainId", trainId, "scheduleDate", datePlus(21)));
        assertEquals(400, status(disabledSchedule));
        assertTrue(errorMessage(disabledSchedule).contains("停用"));
        assertEquals(200, status(doPatch("/api/admin/trains/" + trainId + "/status", admin, Map.of("status", 1))));

        // 无发车计划的列车可以删除
        String tempNo = "DL" + randomUsername("");
        MvcResult tempTrain = doPost("/api/admin/trains", admin,
                trainPayload(tempNo, 1, 2, "08:00:00", "10:30:00", 0, List.of(seat("SECOND_CLASS", "100.00", 10))));
        assertEquals(200, status(tempTrain), responseText(tempTrain));
        MvcResult tempDeleted = doDelete("/api/admin/trains/" + data(tempTrain).path("id").asLong(), admin);
        assertEquals(200, status(tempDeleted), responseText(tempDeleted));

        // 列车模板更新：修改席别与时刻，不影响已生成计划快照
        List<Map<String, Object>> updatedSeats = new ArrayList<>();
        updatedSeats.add(seat("FIRST_CLASS", "220.00", 12));
        updatedSeats.add(seat("SECOND_CLASS", "110.00", 55));
        MvcResult updatedTrain = doPut("/api/admin/trains/" + trainId, admin,
                trainPayload(trainNo, 1, 2, "08:10:00", "10:40:00", 0, updatedSeats));
        assertEquals(200, status(updatedTrain), responseText(updatedTrain));
        assertEquals(150, data(updatedTrain).path("durationMinutes").asInt());
        assertEquals(2, data(updatedTrain).path("seats").size());
        JsonNode scheduleSnapshot = scheduleDetail(scheduleId);
        assertEquals("08:00", scheduleSnapshot.path("departDatetime").asText().substring(11, 16));
        assertEquals(0, new BigDecimal("100.00").compareTo(
                new BigDecimal(inventoryOf(scheduleSnapshot, "SECOND_CLASS").path("price").asText())));
    }

    @Test
    @DisplayName("票价与库存调整：定员不得低于有效订单占用量，可用库存自动重算且不超售")
    void inventoryAdjustmentShouldRespectOccupiedStock() throws Exception {
        String admin = adminToken();
        String demo = demoToken();
        ObjectNode dedicated = createDedicatedSchedule(admin, "CI", 10, new BigDecimal("100.00"), 7);
        long scheduleId = dedicated.path("scheduleId").asLong();
        long inventoryId = dedicated.path("inventoryId").asLong();

        List<Map<String, Object>> twoPassengers = List.of(
                passenger("张小明", "330102199005061234"),
                passenger("李思琪", "330102199203124567"));
        MvcResult created = createOrder(demo, scheduleId, inventoryId, twoPassengers, DEMO_PHONE);
        long orderId = orderIdOf(created);
        assertEquals(200, status(doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "ALIPAY"))));
        assertEquals(8, availableStock(inventoryId));

        // 定员小于已占用 2 张：拒绝
        MvcResult reduced = doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", new BigDecimal("120.00"), "totalStock", 1));
        assertEquals(409, status(reduced));
        assertTrue(errorMessage(reduced).contains("定员不能小于"));
        assertEquals(10, totalStock(inventoryId));
        assertEquals(8, availableStock(inventoryId));

        // 调整为定员 8、票价 120：可用库存自动重算为 6
        MvcResult adjusted = doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", new BigDecimal("120.00"), "totalStock", 8));
        assertEquals(200, status(adjusted), responseText(adjusted));
        JsonNode inventory = data(adjusted);
        assertEquals(0, new BigDecimal("120.00").compareTo(new BigDecimal(inventory.path("price").asText())));
        assertEquals(8, inventory.path("totalStock").asInt());
        assertEquals(2, inventory.path("occupiedStock").asInt());
        assertEquals(6, inventory.path("availableStock").asInt());

        // 将定员收缩到恰好等于占用量 2：余票为 0，新订单应因余票不足失败
        MvcResult full = doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", new BigDecimal("150.00"), "totalStock", 2));
        assertEquals(200, status(full), responseText(full));
        assertEquals(0, data(full).path("availableStock").asInt());
        MvcResult soldOut = createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE);
        assertEquals(409, status(soldOut));
        assertTrue(errorMessage(soldOut).contains("余票不足"));
        assertEquals(0, availableStock(inventoryId));

        // 释放 1 个定员后可以再售出 1 张
        MvcResult oneMore = doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", new BigDecimal("150.00"), "totalStock", 3));
        assertEquals(200, status(oneMore), responseText(oneMore));
        assertEquals(1, data(oneMore).path("availableStock").asInt());
        MvcResult newOrder = createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE);
        assertEquals(200, status(newOrder), responseText(newOrder));
        assertEquals(0, availableStock(inventoryId));

        // 参数校验
        assertEquals(400, status(doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", 0, "totalStock", 10))));
        assertEquals(400, status(doPut("/api/admin/schedules/" + scheduleId + "/inventories/" + inventoryId, admin,
                Map.of("price", 100, "totalStock", -1))));
    }

    @Test
    @DisplayName("管理端数据看板返回完整统计指标与 7 天趋势")
    void dashboardShouldReturnStatistics() throws Exception {
        String admin = adminToken();
        MvcResult result = doGet("/api/admin/dashboard", admin);
        assertEquals(200, status(result), responseText(result));
        JsonNode data = data(result);

        assertTrue(data.path("userCount").asInt() >= 4);
        assertTrue(data.path("stationCount").asInt() >= 15);
        assertTrue(data.path("trainCount").asInt() >= 16);
        assertTrue(data.path("scheduleCount").asInt() >= 224);
        assertTrue(data.path("orderCount").asInt() >= 12);
        assertTrue(data.path("totalRevenue").isNumber());
        assertTrue(data.path("totalRefundAmount").isNumber());
        assertNotNull(data.path("orderTrend"));
        assertEquals(7, data.path("orderTrend").size());
        assertEquals(LocalDate.now().toString(), data.path("orderTrend").get(6).path("date").asText());
        for (JsonNode point : data.path("orderTrend")) {
            assertTrue(point.path("orderCount").isNumber());
            assertTrue(point.path("paidAmount").isNumber());
        }
        assertTrue(data.path("popularRoutes").size() >= 1 && data.path("popularRoutes").size() <= 5);
        assertTrue(data.path("trainTypeDistribution").size() >= 1);
        for (JsonNode item : data.path("trainTypeDistribution")) {
            assertFalse(item.path("label").asText().isBlank());
            assertTrue(item.path("value").asInt() > 0);
        }
    }
}
