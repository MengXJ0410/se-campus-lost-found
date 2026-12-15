package com.trainticket.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单生命周期集成测试：下单扣库存、模拟支付、取消、超时自动取消、退票退款、权限归属与数据校验。
 */
class OrderLifecycleIntegrationTest extends IntegrationTestSupport {

    private BigDecimal expectedFeeRate(JsonNode order) {
        LocalDateTime depart = LocalDateTime.parse(order.path("departDatetime").asText());
        Duration remaining = Duration.between(LocalDateTime.now(), depart);
        if (remaining.compareTo(Duration.ofHours(48)) >= 0) {
            return new BigDecimal("0.05");
        }
        if (remaining.compareTo(Duration.ofHours(24)) >= 0) {
            return new BigDecimal("0.10");
        }
        return new BigDecimal("0.20");
    }

    @Test
    @DisplayName("下单扣库存 → 模拟支付 → 退票预览 → 退票退款 → 防止重复退票，库存全程一致")
    void createPayAndRefundOrderShouldKeepStockConsistent() throws Exception {
        String demo = demoToken();
        long scheduleId = seedScheduleId("G101", 2);
        JsonNode schedule = scheduleDetail(scheduleId);
        JsonNode inventory = inventoryOf(schedule, "SECOND_CLASS");
        long inventoryId = inventory.path("id").asLong();
        int before = inventory.path("availableStock").asInt();
        assertTrue(before >= 2, "种子库存应至少剩余 2 张");

        List<Map<String, Object>> passengers = List.of(
                passenger("张小明", "330102199005061234"),
                passenger("李思琪", "330102199203124567"));
        MvcResult createResult = createOrder(demo, scheduleId, inventoryId, passengers, DEMO_PHONE);
        long orderId = orderIdOf(createResult);
        JsonNode created = data(createResult);
        String orderNo = created.path("orderNo").asText();
        assertTrue(orderNo.startsWith("TT"));
        assertEquals("PENDING_PAYMENT", created.path("status").asText());
        assertEquals(2, created.path("quantity").asInt());
        assertEquals(2, created.path("passengers").size());
        assertEquals("G101", created.path("trainNo").asText());
        assertEquals("二等座", created.path("seatTypeLabel").asText());
        assertTrue(created.path("payDeadline").isTextual());

        BigDecimal unitPrice = new BigDecimal(created.path("unitPrice").asText());
        BigDecimal totalAmount = new BigDecimal(created.path("totalAmount").asText());
        assertEquals(0, unitPrice.multiply(BigDecimal.valueOf(2)).compareTo(totalAmount));
        assertEquals(before - 2, availableStock(inventoryId), "下单后可用库存应扣减 2 张");

        // 订单列表与状态筛选
        MvcResult list = doGet("/api/orders?status=PENDING_PAYMENT&keyword=" + orderNo, demo);
        assertEquals(200, status(list), responseText(list));
        assertEquals(1, data(list).path("total").asInt());
        assertEquals(orderId, data(list).path("records").get(0).path("id").asLong());
        assertEquals(2, data(list).path("records").get(0).path("passengers").size());

        // 模拟支付
        MvcResult pay = doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "ALIPAY"));
        assertEquals(200, status(pay), responseText(pay));
        JsonNode paid = data(pay);
        assertEquals("PAID", paid.path("status").asText());
        assertEquals("ALIPAY", paid.path("paymentMethod").asText());
        assertEquals("支付宝", paid.path("paymentMethodLabel").asText());
        assertFalse(paid.path("payTime").isNull());
        assertEquals(before - 2, availableStock(inventoryId), "支付不应改变已扣减的库存");

        MvcResult payAgain = doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "ALIPAY"));
        assertEquals(409, status(payAgain), "已支付订单不应重复支付");

        // 退票预览
        MvcResult previewResult = doGet("/api/orders/" + orderId + "/refund-preview", demo);
        assertEquals(200, status(previewResult), responseText(previewResult));
        JsonNode preview = data(previewResult);
        assertTrue(preview.path("refundable").asBoolean());
        BigDecimal rate = expectedFeeRate(paid);
        BigDecimal expectedFee = totalAmount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal expectedRefund = totalAmount.subtract(expectedFee);
        assertEquals(0, rate.compareTo(new BigDecimal(preview.path("feeRate").asText())));
        assertEquals(0, expectedFee.compareTo(new BigDecimal(preview.path("feeAmount").asText())));
        assertEquals(0, expectedRefund.compareTo(new BigDecimal(preview.path("refundAmount").asText())));
        assertEquals(totalAmount, new BigDecimal(preview.path("totalAmount").asText()));
        assertTrue(preview.path("hoursBeforeDeparture").asLong() >= 24);

        // 确认退票
        MvcResult refundResult = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "集成测试退票"));
        assertEquals(200, status(refundResult), responseText(refundResult));
        JsonNode refunded = data(refundResult);
        assertEquals("REFUNDED", refunded.path("status").asText());
        assertEquals(0, expectedRefund.compareTo(new BigDecimal(refunded.path("refundAmount").asText())));
        assertEquals(0, expectedFee.compareTo(new BigDecimal(refunded.path("refundFee").asText())));
        assertTrue(refunded.path("refundNo").asText().startsWith("RF"));
        assertEquals("集成测试退票", refunded.path("refundReason").asText());
        assertFalse(refunded.path("refundTime").isNull());
        assertEquals(before, availableStock(inventoryId), "退票后库存应恢复");

        Integer refundRecords = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refund_record WHERE order_id = ?", Integer.class, orderId);
        assertEquals(1, refundRecords);

        // 重复退票与重复预览均被拒绝，库存不再变化
        MvcResult refundAgain = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "重复退票"));
        assertEquals(409, status(refundAgain));
        assertTrue(errorMessage(refundAgain).contains("请勿重复退票"));
        assertEquals(before, availableStock(inventoryId));

        MvcResult previewAgain = doGet("/api/orders/" + orderId + "/refund-preview", demo);
        assertEquals(200, status(previewAgain));
        assertFalse(data(previewAgain).path("refundable").asBoolean());
        assertTrue(data(previewAgain).path("message").asText().contains("请勿重复退票"));

        refundRecords = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refund_record WHERE order_id = ?", Integer.class, orderId);
        assertEquals(1, refundRecords);
    }

    @Test
    @DisplayName("用户取消与管理端取消待支付订单均应释放库存，且取消后不可支付或重复取消")
    void cancelPendingOrdersShouldReleaseStock() throws Exception {
        String demo = demoToken();
        String admin = adminToken();

        long scheduleId = seedScheduleId("G103", 1);
        JsonNode schedule = scheduleDetail(scheduleId);
        JsonNode inventory = inventoryOf(schedule, "SECOND_CLASS");
        long inventoryId = inventory.path("id").asLong();
        int before = inventory.path("availableStock").asInt();

        long orderId = orderIdOf(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        assertEquals(before - 1, availableStock(inventoryId));

        MvcResult cancel = doPost("/api/orders/" + orderId + "/cancel", demo, null);
        assertEquals(200, status(cancel), responseText(cancel));
        assertEquals("CANCELLED", data(cancel).path("status").asText());
        assertFalse(data(cancel).path("cancelTime").isNull());
        assertEquals(before, availableStock(inventoryId), "取消订单后库存应恢复");

        assertEquals(409, status(doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "ALIPAY"))),
                "已取消订单不可支付");
        assertEquals(409, status(doPost("/api/orders/" + orderId + "/cancel", demo, null)), "不可重复取消");
        assertEquals(before, availableStock(inventoryId));

        // 管理端取消待支付订单
        long scheduleId2 = seedScheduleId("G7301", 2);
        JsonNode schedule2 = scheduleDetail(scheduleId2);
        JsonNode inventory2 = inventoryOf(schedule2, "FIRST_CLASS");
        long inventoryId2 = inventory2.path("id").asLong();
        int before2 = inventory2.path("availableStock").asInt();
        long orderId2 = orderIdOf(createOrder(demo, scheduleId2, inventoryId2, defaultPassengers(), DEMO_PHONE));
        assertEquals(before2 - 1, availableStock(inventoryId2));

        MvcResult adminCancel = doPost("/api/admin/orders/" + orderId2 + "/cancel", admin, null);
        assertEquals(200, status(adminCancel), responseText(adminCancel));
        assertEquals("CANCELLED", data(adminCancel).path("status").asText());
        assertEquals(before2, availableStock(inventoryId2));
        assertEquals(409, status(doPost("/api/admin/orders/" + orderId2 + "/cancel", admin, null)));
        assertEquals(409, status(doPost("/api/admin/orders/" + orderId + "/cancel", admin, null)),
                "已取消订单不可再次由管理员取消");

        MvcResult adminDetail = doGet("/api/admin/orders/" + orderId2, admin);
        assertEquals(200, status(adminDetail));
        assertEquals("CANCELLED", data(adminDetail).path("status").asText());
        assertEquals(1, data(adminDetail).path("passengers").size());
    }

    @Test
    @DisplayName("超过支付时限的待支付订单在支付时自动取消并释放库存")
    void expiredPendingOrderShouldAutoCancelOnPay() throws Exception {
        String demo = demoToken();
        long scheduleId = seedScheduleId("G7503", 1);
        JsonNode schedule = scheduleDetail(scheduleId);
        JsonNode inventory = inventoryOf(schedule, "SECOND_CLASS");
        long inventoryId = inventory.path("id").asLong();
        int before = inventory.path("availableStock").asInt();

        long orderId = orderIdOf(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        assertEquals(before - 1, availableStock(inventoryId));

        MvcResult pendingPreview = doGet("/api/orders/" + orderId + "/refund-preview", demo);
        assertEquals(200, status(pendingPreview));
        assertFalse(data(pendingPreview).path("refundable").asBoolean());
        assertTrue(data(pendingPreview).path("message").asText().contains("尚未支付"));

        // 模拟支付截止时间已过
        jdbcTemplate.update("UPDATE ticket_order SET pay_deadline = DATE_SUB(NOW(), INTERVAL 1 MINUTE) WHERE id = ?", orderId);

        MvcResult pay = doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "WECHAT"));
        assertEquals(409, status(pay), responseText(pay));
        assertTrue(errorMessage(pay).contains("支付时限") || errorMessage(pay).contains("自动取消"));
        assertEquals("CANCELLED", orderStatus(orderId), "超时订单应由独立事务立即取消");
        assertFalse(jdbcTemplate.queryForObject("SELECT cancel_time IS NOT NULL FROM ticket_order WHERE id = ?",
                Boolean.class, orderId).equals(Boolean.FALSE));
        assertEquals(before, availableStock(inventoryId), "超时取消后库存应恢复");

        MvcResult detail = doGet("/api/orders/" + orderId, demo);
        assertEquals(200, status(detail));
        assertEquals("CANCELLED", data(detail).path("status").asText());
        assertEquals(409, status(doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "WECHAT"))));
    }

    @Test
    @DisplayName("订单归属校验：其他用户无法查看或操作他人订单，参数校验失败不扣库存")
    void ownershipAndValidationRules() throws Exception {
        String demo = demoToken();
        String alice = login("alice", USER_PASSWORD);
        long scheduleId = seedScheduleId("G7503", 2);
        JsonNode schedule = scheduleDetail(scheduleId);
        JsonNode inventory = inventoryOf(schedule, "SECOND_CLASS");
        long inventoryId = inventory.path("id").asLong();
        int before = inventory.path("availableStock").asInt();

        long orderId = orderIdOf(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        assertEquals(before - 1, availableStock(inventoryId));

        assertEquals(404, status(doGet("/api/orders/" + orderId, alice)));
        assertEquals(404, status(doPost("/api/orders/" + orderId + "/pay", alice, Map.of("paymentMethod", "ALIPAY"))));
        assertEquals(404, status(doPost("/api/orders/" + orderId + "/cancel", alice, null)));
        assertEquals(404, status(doGet("/api/orders/" + orderId + "/refund-preview", alice)));
        assertEquals(404, status(doPost("/api/orders/" + orderId + "/refund", alice, Map.of("reason", "越权"))));
        assertEquals("PENDING_PAYMENT", orderStatus(orderId), "越权操作不应改变订单状态");
        assertEquals(before - 1, availableStock(inventoryId), "越权操作不应改变库存");

        // 重复乘车人
        List<Map<String, Object>> duplicate = new ArrayList<>();
        duplicate.add(passenger("张小明", "330102199005061234"));
        duplicate.add(passenger("张小明2", "330102199005061234"));
        MvcResult dupResult = createOrder(demo, scheduleId, inventoryId, duplicate, DEMO_PHONE);
        assertEquals(400, status(dupResult));
        assertTrue(errorMessage(dupResult).contains("重复乘车人"));

        // 身份证格式错误
        MvcResult badIdCard = createOrder(demo, scheduleId, inventoryId,
                List.of(passenger("测试", "12345")), DEMO_PHONE);
        assertEquals(400, status(badIdCard));

        // 超过 4 人
        List<Map<String, Object>> five = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            five.add(passenger("测试" + i, "33010219900101123" + i));
        }
        assertEquals(400, status(createOrder(demo, scheduleId, inventoryId, five, DEMO_PHONE)));

        // 无乘车人
        assertEquals(400, status(createOrder(demo, scheduleId, inventoryId, List.of(), DEMO_PHONE)));

        // 手机号格式错误
        assertEquals(400, status(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), "12345")));

        // 席别与发车计划不匹配
        long otherScheduleId = seedScheduleId("G101", 1);
        JsonNode otherInventory = inventoryOf(scheduleDetail(otherScheduleId), "SECOND_CLASS");
        long otherInventoryId = otherInventory.path("id").asLong();
        int otherBefore = otherInventory.path("availableStock").asInt();
        MvcResult mismatch = createOrder(demo, otherScheduleId, inventoryId, defaultPassengers(), DEMO_PHONE);
        assertEquals(404, status(mismatch));
        assertEquals(otherBefore, availableStock(otherInventoryId));
        assertEquals(before - 1, availableStock(inventoryId));

        // 清理：取消有效待支付订单并恢复库存
        MvcResult cancel = doPost("/api/orders/" + orderId + "/cancel", demo, null);
        assertEquals(200, status(cancel));
        assertEquals(before, availableStock(inventoryId));
    }

    @Test
    @DisplayName("发车前 2 小时内与已发车不可退票；恢复发车时间后可正常退票")
    void refundShouldBeRejectedNearOrAfterDeparture() throws Exception {
        String demo = demoToken();
        long scheduleId = seedScheduleId("G103", 2);
        JsonNode schedule = scheduleDetail(scheduleId);
        JsonNode inventory = inventoryOf(schedule, "SECOND_CLASS");
        long inventoryId = inventory.path("id").asLong();
        int before = inventory.path("availableStock").asInt();

        LocalDateTime originalDepart = jdbcTemplate.queryForObject(
                "SELECT depart_datetime FROM train_schedule WHERE id = ?", LocalDateTime.class, scheduleId);
        LocalDateTime originalArrive = jdbcTemplate.queryForObject(
                "SELECT arrive_datetime FROM train_schedule WHERE id = ?", LocalDateTime.class, scheduleId);

        long orderId = orderIdOf(createOrder(demo, scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        MvcResult pay = doPost("/api/orders/" + orderId + "/pay", demo, Map.of("paymentMethod", "WECHAT"));
        assertEquals(200, status(pay), responseText(pay));
        assertEquals(before - 1, availableStock(inventoryId));

        try {
            // 距发车 1 小时：不足 2 小时，不可退
            LocalDateTime soon = LocalDateTime.now().plusHours(1);
            updateScheduleTime(scheduleId, soon, soon.plusHours(2));
            JsonNode nearPreview = data(doGet("/api/orders/" + orderId + "/refund-preview", demo));
            assertFalse(nearPreview.path("refundable").asBoolean());
            assertTrue(nearPreview.path("message").asText().contains("不足 2 小时"));
            MvcResult nearRefund = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "临近发车"));
            assertEquals(409, status(nearRefund));
            assertTrue(errorMessage(nearRefund).contains("不足 2 小时"));
            assertEquals(before - 1, availableStock(inventoryId));
            assertEquals("PAID", orderStatus(orderId));

            // 已发车：不可退
            LocalDateTime past = LocalDateTime.now().minusMinutes(5);
            updateScheduleTime(scheduleId, past, past.plusHours(2));
            JsonNode departedPreview = data(doGet("/api/orders/" + orderId + "/refund-preview", demo));
            assertFalse(departedPreview.path("refundable").asBoolean());
            assertTrue(departedPreview.path("message").asText().contains("已发车"));
            MvcResult departedRefund = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "已发车"));
            assertEquals(409, status(departedRefund));
            assertTrue(errorMessage(departedRefund).contains("已发车"));
            assertEquals(before - 1, availableStock(inventoryId));
            assertEquals("PAID", orderStatus(orderId));
        } finally {
            updateScheduleTime(scheduleId, originalDepart, originalArrive);
        }

        // 恢复原发车时间后可以正常退票
        JsonNode preview = data(doGet("/api/orders/" + orderId + "/refund-preview", demo));
        assertTrue(preview.path("refundable").asBoolean());
        MvcResult refund = doPost("/api/orders/" + orderId + "/refund", demo, Map.of("reason", "恢复正常后退票"));
        assertEquals(200, status(refund), responseText(refund));
        assertEquals("REFUNDED", data(refund).path("status").asText());
        assertEquals(before, availableStock(inventoryId));
        assertNotEquals(0, new BigDecimal(data(refund).path("refundAmount").asText()).compareTo(BigDecimal.ZERO));
    }

    private void updateScheduleTime(long scheduleId, LocalDateTime depart, LocalDateTime arrive) {
        jdbcTemplate.update("UPDATE train_schedule SET depart_datetime = ?, arrive_datetime = ? WHERE id = ?",
                Timestamp.valueOf(depart), Timestamp.valueOf(arrive), scheduleId);
    }
}
