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
    @DisplayName("公开查询仅返回公示中信息，并包含分类、地点、发布者信息；种子信息无预置图片")
    void publicSearchShouldReturnPublishedSeedPosts() throws Exception {
        MvcResult result = doGet("/api/posts?page=1&size=50", null);
        assertEquals(200, status(result), responseText(result));
        JsonNode data = data(result);
        assertTrue(data.path("total").asInt() >= 10);
        for (JsonNode record : data.path("records")) {
            assertEquals("PUBLISHED", record.path("status").asText());
            assertFalse(record.path("categoryName").asText().isBlank());
            assertFalse(record.path("locationName").asText().isBlank());
            assertFalse(record.path("publisherRealName").asText().isBlank());
            assertTrue(record.path("postType").asText().equals("LOST") || record.path("postType").asText().equals("FOUND"));
        }
        JsonNode umbrella = findByTitle(data.path("records"), "黑色雨伞");
        assertNotNull(umbrella);
        assertEquals("FOUND", umbrella.path("postType").asText());
        assertEquals("失物招领", umbrella.path("postTypeLabel").asText());
        assertEquals("雨伞水杯", umbrella.path("categoryName").asText());
        assertEquals("图书馆", umbrella.path("locationName").asText());
        assertEquals("孟鑫杰", umbrella.path("publisherRealName").asText());
        assertTrue(umbrella.path("coverImage").isNull(), "除两张实拍图外，种子信息不应预置图片");
        assertEquals(0, umbrella.path("images").size());
        assertTrue(umbrella.path("viewCount").asInt() >= 0);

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
        assertEquals(0, detail.path("images").size());
        assertTrue(detail.path("description").asText().contains("校徽挂件"));

        MvcResult byKeyword = doGet("/api/posts", null, Map.of("keyword", "雨伞"));
        assertEquals(200, status(byKeyword));
        assertTrue(data(byKeyword).path("total").asInt() >= 1);
        for (JsonNode record : data(byKeyword).path("records")) {
            assertTrue(record.path("title").asText().contains("雨伞") || record.path("description").asText().contains("雨伞"));
        }
        assertNotNull(findByTitle(data(byKeyword).path("records"), "黑色雨伞"));

        MvcResult byType = doGet("/api/posts?postType=LOST&size=50", null);
        assertTrue(data(byType).path("total").asInt() >= 1);
        for (JsonNode record : data(byType).path("records")) {
            assertEquals("LOST", record.path("postType").asText());
        }

        MvcResult byCategory = doGet("/api/posts?categoryId=2&size=50", null);
        assertTrue(data(byCategory).path("total").asInt() >= 1);
        for (JsonNode record : data(byCategory).path("records")) {
            assertEquals(2, record.path("categoryId").asInt());
        }

        MvcResult byLocation = doGet("/api/posts?locationId=1&size=50", null);
        assertTrue(data(byLocation).path("total").asInt() >= 1);
        for (JsonNode record : data(byLocation).path("records")) {
            assertEquals(1, record.path("locationId").asInt());
        }

        String from = LocalDate.now().minusDays(1).toString();
        String to = LocalDate.now().toString();
        MvcResult byDate = doGet("/api/posts?dateFrom=" + from + "&dateTo=" + to + "&size=50", null);
        assertTrue(data(byDate).path("total").asInt() >= 1);
        for (JsonNode record : data(byDate).path("records")) {
            LocalDate eventDate = LocalDate.parse(record.path("eventTime").asText().substring(0, 10));
            assertFalse(eventDate.isBefore(LocalDate.now().minusDays(1)));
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
        assertTrue(data(paged).path("total").asInt() >= 10);
        assertTrue(data(paged).path("pages").asLong() >= 5);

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
        MvcResult pendingKeyword = doGet("/api/posts", null, Map.of("keyword", "钱包"));
        assertEquals(200, status(pendingKeyword));
        assertEquals(0, data(pendingKeyword).path("total").asInt(), "待审核信息不应被公开搜索到");

        MvcResult offShelfKeyword = doGet("/api/posts", null, Map.of("keyword", "公交卡"));
        assertEquals(0, data(offShelfKeyword).path("total").asInt(), "已下架信息不应被公开搜索到");

        assertEquals(404, status(doGet("/api/posts/13", null)), "待审核信息详情应 404");
        assertEquals(404, status(doGet("/api/posts/14", null)), "审核驳回信息详情应 404");
        assertEquals(404, status(doGet("/api/posts/15", null)), "已下架信息详情应 404");
        assertEquals(404, status(doGet("/api/posts/99999999", null)));
    }
}
