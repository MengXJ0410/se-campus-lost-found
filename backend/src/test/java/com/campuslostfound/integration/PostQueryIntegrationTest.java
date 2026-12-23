package com.campuslostfound.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 公开信息查询、筛选、排序、分页与访问控制的接口集成测试。
 */
class PostQueryIntegrationTest extends IntegrationTestSupport {

    private String enc(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private JsonNode findByTitle(JsonNode records, String keyword) {
        for (JsonNode record : records) {
            if (record.path("title").asText().contains(keyword)) {
                return record;
            }
        }
        return null;
    }

    @Test
    @DisplayName("公开查询仅返回公示中信息，并包含分类、地点、发布者信息；种子信息仅保留两条实拍图信息")
    void publicSearchShouldReturnPublishedSeedPosts() throws Exception {
        MvcResult result = doGet("/api/posts?page=1&size=50", null);
        assertEquals(200, status(result), responseText(result));
        JsonNode data = data(result);
        assertTrue(data.path("total").asInt() >= 2);
        for (JsonNode record : data.path("records")) {
            assertEquals("PUBLISHED", record.path("status").asText());
            assertFalse(record.path("categoryName").asText().isBlank());
            assertFalse(record.path("locationName").asText().isBlank());
            assertFalse(record.path("publisherRealName").asText().isBlank());
            assertTrue(record.path("postType").asText().equals("LOST") || record.path("postType").asText().equals("FOUND"));
        }

        JsonNode powerbank = findByTitle(data.path("records"), "小米充电宝");
        assertNotNull(powerbank, "应包含小米充电宝实拍图种子信息");
        assertEquals("FOUND", powerbank.path("postType").asText());
        assertEquals("实验室619", powerbank.path("locationName").asText());
        assertEquals("实验室619倒数第三排", powerbank.path("placeDetail").asText());
        assertEquals("/uploads/images/seed-xiaomi-powerbank-619.jpg", powerbank.path("coverImage").asText());
        assertEquals(1, powerbank.path("images").size());
        assertEquals("/uploads/images/seed-xiaomi-powerbank-619.jpg",
                powerbank.path("images").get(0).path("imageUrl").asText());

        JsonNode earbuds = findByTitle(data.path("records"), "OPPO 蓝牙耳机");
        assertNotNull(earbuds, "应包含 OPPO 蓝牙耳机实拍图种子信息");
        assertEquals("FOUND", earbuds.path("postType").asText());
        assertEquals("教室621", earbuds.path("locationName").asText());
        assertEquals("教室621窗台", earbuds.path("placeDetail").asText());
        assertEquals("/uploads/images/seed-oppo-earbuds-621.jpg", earbuds.path("coverImage").asText());
        assertEquals(1, earbuds.path("images").size());
    }

    @Test
    @DisplayName("公开详情会累加浏览量；筛选、关键词、日期范围、排序与分页均生效")
    void detailAndFiltersSortingPagination() throws Exception {
        long postId = 1L;
        JsonNode before = data(doGet("/api/posts/" + postId, null));
        int viewsBefore = before.path("viewCount").asInt();
        JsonNode detail = data(doGet("/api/posts/" + postId, null));
        assertEquals(viewsBefore + 1, detail.path("viewCount").asInt(), "每次查看详情应累加浏览量");
        assertEquals("PUBLISHED", detail.path("status").asText());
        assertEquals(1, detail.path("images").size());
        assertTrue(detail.path("description").asText().contains("小米充电宝"));

        MvcResult byKeyword = doGet("/api/posts", null, Map.of("keyword", "充电宝"));
        assertEquals(200, status(byKeyword));
        assertTrue(data(byKeyword).path("total").asInt() >= 1);
        for (JsonNode record : data(byKeyword).path("records")) {
            assertTrue(record.path("title").asText().contains("充电宝") || record.path("description").asText().contains("充电宝"));
        }
        assertNotNull(findByTitle(data(byKeyword).path("records"), "小米充电宝"));

        MvcResult byType = doGet("/api/posts?postType=FOUND&size=50", null);
        assertTrue(data(byType).path("total").asInt() >= 2);
        for (JsonNode record : data(byType).path("records")) {
            assertEquals("FOUND", record.path("postType").asText());
        }

        MvcResult byCategory = doGet("/api/posts?categoryId=2&size=50", null);
        assertTrue(data(byCategory).path("total").asInt() >= 2);
        for (JsonNode record : data(byCategory).path("records")) {
            assertEquals(2, record.path("categoryId").asInt());
        }

        MvcResult byLocation = doGet("/api/posts?locationId=11&size=50", null);
        assertTrue(data(byLocation).path("total").asInt() >= 1);
        for (JsonNode record : data(byLocation).path("records")) {
            assertEquals(11, record.path("locationId").asInt());
        }

        String from = LocalDate.now().minusDays(2).toString();
        String to = LocalDate.now().toString();
        MvcResult byDate = doGet("/api/posts?dateFrom=" + from + "&dateTo=" + to + "&size=50", null);
        assertTrue(data(byDate).path("total").asInt() >= 1);
        for (JsonNode record : data(byDate).path("records")) {
            LocalDate eventDate = LocalDate.parse(record.path("eventTime").asText().substring(0, 10));
            assertFalse(eventDate.isBefore(LocalDate.now().minusDays(2)));
            assertFalse(eventDate.isAfter(LocalDate.now()));
        }

        MvcResult byEventTime = doGet("/api/posts?sort=eventTime&size=20", null);
        List<String> times = new ArrayList<>();
        for (JsonNode record : data(byEventTime).path("records")) {
            times.add(record.path("eventTime").asText());
        }
        for (int i = 1; i < times.size(); i++) {
            assertTrue(times.get(i - 1).compareTo(times.get(i)) >= 0, "按发生时间排序应为倒序");
        }

        MvcResult paged = doGet("/api/posts?page=1&size=2", null);
        assertEquals(2, data(paged).path("records").size());
        assertEquals(2, data(paged).path("size").asInt());
        assertTrue(data(paged).path("total").asInt() >= 2);
        assertTrue(data(paged).path("pages").asLong() >= 1);

        MvcResult hot = doGet("/api/locations/hot", null);
        assertEquals(200, status(hot));
        assertTrue(data(hot).size() >= 1 && data(hot).size() <= 6);
        assertTrue(data(hot).get(0).path("postCount").asLong() >= 1);
    }

    @Test
    @DisplayName("非法查询参数应返回 400 及明确提示")
    void invalidQueryParamsShouldReturn400() throws Exception {
        MvcResult badRange = doGet("/api/posts?dateFrom=" + LocalDate.now() + "&dateTo=" + LocalDate.now().minusDays(1), null);
        assertEquals(400, status(badRange));
        assertTrue(errorMessage(badRange).contains("开始日期不能晚于结束日期"));

        MvcResult badSort = doGet("/api/posts?sort=hot", null);
        assertEquals(400, status(badSort));
        assertTrue(errorMessage(badSort).contains("排序方式"));

        assertEquals(400, status(doGet("/api/posts?postType=UNKNOWN", null)));
        assertEquals(400, status(doGet("/api/posts?page=0", null)));
        assertEquals(400, status(doGet("/api/posts?size=100", null)));
    }

    @Test
    @DisplayName("待审核、审核驳回、已下架信息不出现在公开查询中，公开详情返回 404")
    void nonPublicPostsShouldBeHidden() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);

        String pendingTitle = "待审核隐藏-" + randomLetters(5);
        MvcResult pendingCreated = doPost("/api/posts", alice, defaultPostPayload(pendingTitle));
        assertEquals(200, status(pendingCreated), responseText(pendingCreated));
        long pendingId = data(pendingCreated).path("id").asLong();
        MvcResult pendingKeyword = doGet("/api/posts", null, Map.of("keyword", pendingTitle));
        assertEquals(200, status(pendingKeyword));
        assertEquals(0, data(pendingKeyword).path("total").asInt(), "待审核信息不应被公开搜索到");
        assertEquals(404, status(doGet("/api/posts/" + pendingId, null)), "待审核信息详情应 404");

        String rejectedTitle = "驳回隐藏-" + randomLetters(5);
        MvcResult rejectedCreated = doPost("/api/posts", alice, defaultPostPayload(rejectedTitle));
        long rejectedId = data(rejectedCreated).path("id").asLong();
        assertEquals(200, status(doPost("/api/admin/posts/" + rejectedId + "/review", admin,
                Map.of("approved", false, "auditRemark", "测试驳回"))));
        assertEquals(0, data(doGet("/api/posts", null, Map.of("keyword", rejectedTitle))).path("total").asInt());
        assertEquals(404, status(doGet("/api/posts/" + rejectedId, null)), "审核驳回信息详情应 404");

        String offShelfTitle = "下架隐藏-" + randomLetters(5);
        long offShelfId = createPublishedPost(admin, alice, offShelfTitle).path("id").asLong();
        assertEquals(200, status(doPatch("/api/admin/posts/" + offShelfId + "/off-shelf", admin,
                Map.of("auditRemark", "测试下架"))));
        assertEquals(0, data(doGet("/api/posts", null, Map.of("keyword", offShelfTitle))).path("total").asInt(),
                "已下架信息不应被公开搜索到");
        assertEquals(404, status(doGet("/api/posts/" + offShelfId, null)), "已下架信息详情应 404");
        assertEquals(404, status(doGet("/api/posts/99999999", null)));
    }
}
