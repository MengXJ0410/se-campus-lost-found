package com.trainticket.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 车票综合查询、筛选、排序、分页及计划状态对查询结果影响的接口集成测试。
 */
class TicketQueryIntegrationTest extends IntegrationTestSupport {

    private String searchUrl(String extra) {
        return "/api/tickets/search?fromStationId=1&toStationId=2&date=" + datePlus(1) + (extra == null ? "" : extra);
    }

    private JsonNode findByTrainNo(JsonNode records, String trainNo) {
        for (JsonNode record : records) {
            if (trainNo.equals(record.path("trainNo").asText())) {
                return record;
            }
        }
        return null;
    }

    @Test
    @DisplayName("北京南到上海虹桥次日查询应返回 G101/G103 及完整席别信息")
    void searchShouldReturnSeedSchedulesWithInventories() throws Exception {
        MvcResult result = doGet(searchUrl(null), null);
        assertEquals(200, status(result), responseText(result));
        JsonNode data = data(result);
        assertTrue(data.path("total").asInt() >= 2);
        JsonNode g101 = findByTrainNo(data.path("records"), "G101");
        assertNotNull(g101, "应包含 G101");
        assertNotNull(findByTrainNo(data.path("records"), "G103"), "应包含 G103");

        assertEquals("HIGH_SPEED", g101.path("trainType").asText());
        assertEquals("高铁", g101.path("trainTypeLabel").asText());
        assertEquals("北京南", g101.path("startStationName").asText());
        assertEquals("上海虹桥", g101.path("endStationName").asText());
        assertEquals(268, g101.path("durationMinutes").asInt());
        assertEquals(3, g101.path("inventories").size());
        assertEquals(0, new BigDecimal("553.00").compareTo(new BigDecimal(g101.path("minPrice").asText())));
        assertTrue(g101.path("bookable").asBoolean());
        assertTrue(g101.path("totalAvailable").asInt() > 0);
        for (JsonNode inventory : g101.path("inventories")) {
            assertFalse(inventory.path("seatTypeLabel").asText().isBlank());
            assertTrue(inventory.path("availableStock").asInt() >= 0);
            assertTrue(inventory.path("availableStock").asInt() <= inventory.path("totalStock").asInt());
        }
    }

    @Test
    @DisplayName("车型与价格区间筛选、价格/历时排序以及分页应正确生效")
    void filtersSortingAndPagination() throws Exception {
        MvcResult filtered = doGet(searchUrl("&trainType=HIGH_SPEED&minPrice=500&maxPrice=600"), null);
        assertEquals(200, status(filtered));
        JsonNode filteredData = data(filtered);
        assertTrue(filteredData.path("total").asInt() >= 2);
        for (JsonNode record : filteredData.path("records")) {
            assertEquals("HIGH_SPEED", record.path("trainType").asText());
            assertTrue(hasInventoryInPriceRange(record.path("inventories"), new BigDecimal("500"), new BigDecimal("600")));
        }

        MvcResult none = doGet(searchUrl("&maxPrice=100"), null);
        assertEquals(200, status(none));
        assertEquals(0, data(none).path("total").asInt());
        assertEquals(0, data(none).path("records").size());

        MvcResult byPrice = doGet(searchUrl("&sort=price"), null);
        assertEquals(200, status(byPrice));
        List<BigDecimal> prices = new ArrayList<>();
        for (JsonNode record : data(byPrice).path("records")) {
            prices.add(new BigDecimal(record.path("minPrice").asText()));
        }
        for (int i = 1; i < prices.size(); i++) {
            assertTrue(prices.get(i - 1).compareTo(prices.get(i)) <= 0, "价格排序应为升序");
        }

        MvcResult byDuration = doGet(searchUrl("&sort=duration"), null);
        assertEquals(200, status(byDuration));
        int previous = -1;
        for (JsonNode record : data(byDuration).path("records")) {
            int duration = record.path("durationMinutes").asInt();
            assertTrue(duration >= previous, "历时排序应为升序");
            previous = duration;
        }

        MvcResult paged = doGet(searchUrl("&page=1&size=1"), null);
        assertEquals(200, status(paged));
        JsonNode pageData = data(paged);
        assertEquals(1, pageData.path("records").size());
        assertTrue(pageData.path("total").asInt() >= 2);
        assertEquals(1, pageData.path("page").asInt());
        assertEquals(1, pageData.path("size").asInt());
        assertTrue(pageData.path("pages").asLong() >= 2);
    }

    private boolean hasInventoryInPriceRange(JsonNode inventories, BigDecimal min, BigDecimal max) {
        for (JsonNode inventory : inventories) {
            BigDecimal price = new BigDecimal(inventory.path("price").asText());
            if (inventory.path("availableStock").asInt() > 0
                    && price.compareTo(min) >= 0 && price.compareTo(max) <= 0) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("查询参数非法时应返回 400 及明确提示")
    void invalidSearchQueriesShouldReturn400() throws Exception {
        MvcResult sameStation = doGet("/api/tickets/search?fromStationId=1&toStationId=1&date=" + datePlus(1), null);
        assertEquals(400, status(sameStation));
        assertTrue(errorMessage(sameStation).contains("不能相同"));

        MvcResult past = doGet("/api/tickets/search?fromStationId=1&toStationId=2&date="
                + LocalDate.now().minusDays(1), null);
        assertEquals(400, status(past));
        assertTrue(errorMessage(past).contains("不能早于今天"));

        MvcResult missingDate = doGet("/api/tickets/search?fromStationId=1&toStationId=2", null);
        assertEquals(400, status(missingDate));

        MvcResult badPrice = doGet(searchUrl("&minPrice=600&maxPrice=100"), null);
        assertEquals(400, status(badPrice));
        assertTrue(errorMessage(badPrice).contains("最低价格不能高于最高价格"));

        MvcResult badSort = doGet(searchUrl("&sort=unknown"), null);
        assertEquals(400, status(badSort));
        assertTrue(errorMessage(badSort).contains("排序方式"));

        MvcResult badType = doGet(searchUrl("&trainType=SPACESHIP"), null);
        assertEquals(400, status(badType));

        MvcResult negativePrice = doGet(searchUrl("&minPrice=-1"), null);
        assertEquals(400, status(negativePrice));
    }

    @Test
    @DisplayName("公开计划详情返回各席别库存，不存在的计划返回 404")
    void publicScheduleDetail() throws Exception {
        long scheduleId = seedScheduleId("G101", 1);
        JsonNode detail = scheduleDetail(scheduleId);
        assertEquals("G101", detail.path("trainNo").asText());
        assertEquals(3, detail.path("inventories").size());
        assertTrue(detail.path("bookable").asBoolean());
        JsonNode secondClass = inventoryOf(detail, "SECOND_CLASS");
        assertEquals("二等座", secondClass.path("seatTypeLabel").asText());
        assertEquals(0, new BigDecimal("553.00").compareTo(new BigDecimal(secondClass.path("price").asText())));

        MvcResult missing = doGet("/api/tickets/schedules/999999999", null);
        assertEquals(404, status(missing));
    }

    @Test
    @DisplayName("停售或停运的计划不再出现在用户端查询结果中")
    void suspendedScheduleShouldDisappearFromSearch() throws Exception {
        String admin = adminToken();
        long g103Id = seedScheduleId("G103", 13);
        String url = "/api/tickets/search?fromStationId=1&toStationId=2&date=" + datePlus(13);
        try {
            MvcResult before = doGet(url, null);
            assertEquals(200, status(before));
            assertNotNull(findByTrainNo(data(before).path("records"), "G103"));

            MvcResult suspended = doPatch("/api/admin/schedules/" + g103Id + "/status", admin,
                    java.util.Map.of("status", "SUSPENDED"));
            assertEquals(200, status(suspended), responseText(suspended));
            assertEquals("SUSPENDED", data(suspended).path("status").asText());
            assertFalse(data(suspended).path("bookable").asBoolean());

            MvcResult afterSuspend = doGet(url, null);
            assertEquals(200, status(afterSuspend));
            JsonNode records = data(afterSuspend).path("records");
            assertEquals(null, findByTrainNo(records, "G103"), "停售计划不应被用户查询到");
            assertNotNull(findByTrainNo(records, "G101"));

            MvcResult restored = doPatch("/api/admin/schedules/" + g103Id + "/status", admin,
                    java.util.Map.of("status", "OPEN"));
            assertEquals(200, status(restored), responseText(restored));

            MvcResult afterRestore = doGet(url, null);
            assertNotNull(findByTrainNo(data(afterRestore).path("records"), "G103"));
        } finally {
            String current = jdbcTemplate.queryForObject("SELECT status FROM train_schedule WHERE id = ?", String.class, g103Id);
            if (!"OPEN".equals(current)) {
                doPatch("/api/admin/schedules/" + g103Id + "/status", admin, java.util.Map.of("status", "OPEN"));
            }
        }
    }
}
