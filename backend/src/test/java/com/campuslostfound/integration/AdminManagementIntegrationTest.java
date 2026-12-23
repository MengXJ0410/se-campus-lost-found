package com.campuslostfound.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 管理端分类、地点、信息、数据统计与权限隔离集成测试。
 */
class AdminManagementIntegrationTest extends IntegrationTestSupport {

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private boolean listContainsId(JsonNode list, long id) {
        for (JsonNode item : list) {
            if (item.path("id").asLong() == id) {
                return true;
            }
        }
        return false;
    }

    @Test
    @DisplayName("分类管理：新增、重名校验、停用后不可用于发布、有信息的分类不可删除、空分类可删除")
    void categoryManagement() throws Exception {
        String admin = adminToken();
        String demo = demoToken();
        assertEquals(403, status(doGet("/api/admin/categories", demo)));
        assertEquals(403, status(doPost("/api/admin/categories", demo, Map.of("name", "越权分类", "sortOrder", 99, "status", 1))));

        String name = "测试分类" + randomLetters(4);
        Map<String, Object> create = new HashMap<>();
        create.put("name", name);
        create.put("sortOrder", 88);
        create.put("status", 1);
        MvcResult created = doPost("/api/admin/categories", admin, create);
        assertEquals(200, status(created), responseText(created));
        long id = data(created).path("id").asLong();
        assertEquals(name, data(created).path("name").asText());
        assertEquals(0, data(created).path("postCount").asLong());
        assertEquals(409, status(doPost("/api/admin/categories", admin, create)), "分类名称不能重复");

        assertEquals(400, status(doPost("/api/admin/categories", admin,
                Map.of("name", "", "sortOrder", 1, "status", 1))));
        MvcResult badStatus = doPost("/api/admin/categories", admin,
                Map.of("name", "非法状态" + randomLetters(3), "sortOrder", 1, "status", 9));
        assertEquals(400, status(badStatus));

        MvcResult update = doPut("/api/admin/categories/" + id, admin,
                Map.of("name", name + "改", "sortOrder", 87, "status", 1));
        assertEquals(200, status(update), responseText(update));
        assertEquals(name + "改", data(update).path("name").asText());
        assertEquals(87, data(update).path("sortOrder").asInt());
        assertTrue(listContainsId(data(doGet("/api/categories", null)), id));

        // 停用后公开列表不返回，且不能用于发布信息
        assertEquals(200, status(doPut("/api/admin/categories/" + id, admin,
                Map.of("name", name + "改", "sortOrder", 87, "status", 0))));
        assertFalse(listContainsId(data(doGet("/api/categories", null)), id));
        Map<String, Object> payload = postPayload("FOUND", "使用停用分类-" + randomLetters(4), id, 1,
                "测试停用分类不能用于发布信息，这是一段足够长的描述文字。", "图书馆一楼大厅", java.util.List.of());
        MvcResult disabledAttempt = doPost("/api/posts", demo, payload);
        assertEquals(400, status(disabledAttempt));
        assertTrue(errorMessage(disabledAttempt).contains("停用"));

        // 停用时重新启用再创建信息，有信息的分类不可删除
        assertEquals(200, status(doPut("/api/admin/categories/" + id, admin,
                Map.of("name", name + "改", "sortOrder", 87, "status", 1))));
        MvcResult post = doPost("/api/posts", demo, payload);
        assertEquals(200, status(post), responseText(post));
        MvcResult inUseDelete = doDelete("/api/admin/categories/" + id, admin);
        assertEquals(409, status(inUseDelete));
        assertTrue(errorMessage(inUseDelete).contains("无法删除"));

        // 种子分类 2 下有多条信息，同样不可删除但可以改名/保持
        assertEquals(409, status(doDelete("/api/admin/categories/2", admin)));

        // 删除空分类
        Map<String, Object> temp = Map.of("name", "临时分类" + randomLetters(4), "sortOrder", 90, "status", 1);
        long tempId = data(doPost("/api/admin/categories", admin, temp)).path("id").asLong();
        assertEquals(200, status(doDelete("/api/admin/categories/" + tempId, admin)));
        assertEquals(404, status(doDelete("/api/admin/categories/" + tempId, admin)));
        assertEquals(404, status(doPut("/api/admin/categories/99999999", admin, create)));
    }

    @Test
    @DisplayName("地点管理：新增、重名校验、停用后隐藏且不可发布、有信息的地点不可删除")
    void locationManagement() throws Exception {
        String admin = adminToken();
        String demo = demoToken();
        assertEquals(403, status(doGet("/api/admin/locations", demo)));
        assertEquals(403, status(doPost("/api/admin/locations", demo,
                Map.of("name", "越权地点", "area", "教学区", "sortOrder", 99, "status", 1))));

        String name = "测试地点" + randomLetters(4);
        Map<String, Object> create = new HashMap<>();
        create.put("name", name);
        create.put("area", "测试区");
        create.put("sortOrder", 88);
        create.put("status", 1);
        MvcResult created = doPost("/api/admin/locations", admin, create);
        assertEquals(200, status(created), responseText(created));
        long id = data(created).path("id").asLong();
        assertEquals(name, data(created).path("name").asText());
        assertEquals("测试区", data(created).path("area").asText());
        assertEquals(409, status(doPost("/api/admin/locations", admin, create)));

        MvcResult missingArea = doPost("/api/admin/locations", admin,
                Map.of("name", "无区域" + randomLetters(3), "sortOrder", 1, "status", 1));
        assertEquals(400, status(missingArea));

        MvcResult update = doPut("/api/admin/locations/" + id, admin,
                Map.of("name", name + "改", "area", "生活区", "sortOrder", 86, "status", 1));
        assertEquals(200, status(update), responseText(update));
        assertEquals("生活区", data(update).path("area").asText());
        assertTrue(listContainsId(data(doGet("/api/locations", null)), id));

        assertEquals(200, status(doPut("/api/admin/locations/" + id, admin,
                Map.of("name", name + "改", "area", "生活区", "sortOrder", 86, "status", 0))));
        assertFalse(listContainsId(data(doGet("/api/locations", null)), id));
        Map<String, Object> payload = postPayload("LOST", "使用停用地点-" + randomLetters(4), 2, id,
                "测试停用地点不能用于发布信息，这是一段足够长的描述文字。", "测试地点附近", java.util.List.of());
        MvcResult disabledAttempt = doPost("/api/posts", demo, payload);
        assertEquals(400, status(disabledAttempt));
        assertTrue(errorMessage(disabledAttempt).contains("停用"));

        assertEquals(200, status(doPut("/api/admin/locations/" + id, admin,
                Map.of("name", name + "改", "area", "生活区", "sortOrder", 86, "status", 1))));
        MvcResult post = doPost("/api/posts", demo, payload);
        assertEquals(200, status(post), responseText(post));
        assertEquals(409, status(doDelete("/api/admin/locations/" + id, admin)));
        assertEquals(409, status(doDelete("/api/admin/locations/11", admin)), "实验室619下有多条信息，不可删除");

        Map<String, Object> temp = Map.of("name", "临时地点" + randomLetters(4), "area", "教学区", "sortOrder", 91, "status", 1);
        long tempId = data(doPost("/api/admin/locations", admin, temp)).path("id").asLong();
        assertEquals(200, status(doDelete("/api/admin/locations/" + tempId, admin)));
        assertEquals(404, status(doDelete("/api/admin/locations/" + tempId, admin)));
    }

    @Test
    @DisplayName("管理员看板：统计口径、招领成功率、近 7 天趋势、分类分布与高发地点 Top 5 正确")
    void dashboardStatistics() throws Exception {
        String admin = adminToken();
        String demo = demoToken();

        MvcResult result = doGet("/api/admin/dashboard", admin);
        assertEquals(200, status(result), responseText(result));
        JsonNode data = data(result);
        assertTrue(data.path("userCount").asLong() >= 4, "普通用户数（不含管理员）");
        assertTrue(data.path("activeUserCount").asLong() >= 4);
        assertTrue(data.path("categoryCount").asLong() >= 7);
        assertTrue(data.path("locationCount").asLong() >= 10);
        assertTrue(data.path("postCount").asLong() >= 2);
        assertTrue(data.path("publishedPostCount").asLong() >= 2);
        assertTrue(data.path("completedPostCount").asLong() >= 0);
        assertTrue(data.path("pendingPostCount").asLong() >= 0);
        assertTrue(data.path("lostPostCount").asLong() >= 0);
        assertTrue(data.path("foundPostCount").asLong() >= 2);
        assertTrue(data.path("claimCount").asLong() >= 0);
        assertTrue(data.path("completedClaimCount").asLong() >= 0);
        assertTrue(data.path("rejectedClaimCount").asLong() >= 0);
        assertTrue(data.path("cancelledClaimCount").asLong() >= 0);

        long validPosts = data.path("publishedPostCount").asLong()
                + data.path("reservedPostCount").asLong()
                + data.path("completedPostCount").asLong();
        BigDecimal expectedRate = BigDecimal.valueOf(data.path("completedPostCount").asLong())
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(validPosts), 2, java.math.RoundingMode.HALF_UP);
        assertEquals(0, expectedRate.compareTo(data.path("successRate").decimalValue()),
                "招领成功率 = 已完成 / (公示中 + 交接中 + 已完成) * 100");
        assertTrue(data.path("successRate").decimalValue().compareTo(BigDecimal.ZERO) >= 0);
        assertTrue(data.path("successRate").decimalValue().compareTo(BigDecimal.valueOf(100)) <= 0);

        JsonNode trend = data.path("postTrend");
        assertEquals(7, trend.size(), "趋势应包含最近 7 天且补齐 0 值日期");
        for (int i = 1; i < trend.size(); i++) {
            assertTrue(trend.get(i - 1).path("date").asText().compareTo(trend.get(i).path("date").asText()) < 0);
            assertTrue(trend.get(i).path("postCount").asLong() >= 0);
            assertTrue(trend.get(i).path("claimCount").asLong() >= 0);
            assertTrue(trend.get(i).path("completedCount").asLong() >= 0);
        }

        JsonNode categories = data.path("categoryDistribution");
        assertTrue(categories.size() >= 1);
        long categorySum = 0;
        for (JsonNode category : categories) {
            assertFalse(category.path("name").asText().isBlank());
            assertEquals(category.path("name").asText(), category.path("label").asText());
            assertTrue(category.path("value").asLong() >= 1);
            categorySum += category.path("value").asLong();
        }
        assertTrue(categorySum >= 1);

        JsonNode hot = data.path("hotLocations");
        assertTrue(hot.size() >= 1 && hot.size() <= 5, "高发地点 Top 5");
        for (int i = 1; i < hot.size(); i++) {
            assertTrue(hot.get(i - 1).path("postCount").asLong() >= hot.get(i).path("postCount").asLong(),
                    "高发地点应按信息数倒序");
        }
        for (JsonNode location : hot) {
            assertFalse(location.path("name").asText().isBlank());
            assertFalse(location.path("area").asText().isBlank());
            assertEquals(location.path("postCount").asLong(),
                    location.path("lostCount").asLong() + location.path("foundCount").asLong());
        }

        assertEquals(403, status(doGet("/api/admin/dashboard", demo)));
        assertEquals(401, status(doGet("/api/admin/dashboard", null)));
    }

    @Test
    @DisplayName("管理端信息管理：按状态/类型/分类/关键词筛选、详情、无认领信息可删除、有认领信息不可删除")
    void adminPostManagement() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String demo = demoToken();

        String pendingTitle = "待审核测试-" + randomLetters(5);
        MvcResult pendingCreated = doPost("/api/posts", alice, defaultPostPayload(pendingTitle));
        assertEquals(200, status(pendingCreated), responseText(pendingCreated));
        MvcResult pending = doGet("/api/admin/posts?status=PENDING_REVIEW&size=50", admin);
        assertEquals(200, status(pending), responseText(pending));
        JsonNode pendingRecords = data(pending).path("records");
        assertTrue(findByTitle(pendingRecords, pendingTitle) != null, "新建待审核信息应出现在管理端列表");
        for (JsonNode record : pendingRecords) {
            assertEquals("PENDING_REVIEW", record.path("status").asText());
        }

        String rejectedTitle = "驳回测试-" + randomLetters(5);
        MvcResult rejectedCreated = doPost("/api/posts", alice, defaultPostPayload(rejectedTitle));
        assertEquals(200, status(rejectedCreated), responseText(rejectedCreated));
        long rejectedId = data(rejectedCreated).path("id").asLong();
        assertEquals(200, status(doPost("/api/admin/posts/" + rejectedId + "/review", admin,
                Map.of("approved", false, "auditRemark", "测试驳回原因"))));
        MvcResult rejected = doGet("/api/admin/posts?status=REJECTED&size=50", admin);
        assertTrue(findByTitle(data(rejected).path("records"), rejectedTitle) != null);
        assertFalse(data(rejected).path("records").get(0).path("auditRemark").asText().isBlank());

        String title = "管理端删除测试-" + randomLetters(5);
        MvcResult created = doPost("/api/posts", alice, defaultPostPayload(title));
        assertEquals(200, status(created));
        long postId = data(created).path("id").asLong();

        MvcResult searched = doGet("/api/admin/posts", admin, Map.of("keyword", title));
        assertEquals(1, data(searched).path("total").asInt(), responseText(searched));
        assertEquals("PENDING_REVIEW", data(searched).path("records").get(0).path("status").asText());
        assertEquals("孟鑫杰",
                findByTitle(data(doGet("/api/admin/posts", admin, Map.of("keyword", "小米充电宝"))).path("records"),
                        "小米充电宝").path("publisherRealName").asText());

        MvcResult detail = doGet("/api/admin/posts", admin, Map.of("keyword", title));
        assertNotNull(data(detail).path("records").get(0).path("publisherRealName").asText());
        assertEquals("李思琪", data(detail).path("records").get(0).path("publisherRealName").asText());

        long claimedPostId = createPublishedPost(admin, alice, "管理端删除保护-" + randomLetters(5)).path("id").asLong();
        createClaimAndGetId(demo, claimedPostId, defaultProof(), "13812345678");
        assertEquals(409, status(doDelete("/api/admin/posts/" + claimedPostId, admin)), "已有认领记录的信息不可删除");
        assertEquals(404, status(doDelete("/api/admin/posts/99999999", admin)));

        MvcResult deleted = doDelete("/api/admin/posts/" + postId, admin);
        assertEquals(200, status(deleted), responseText(deleted));
        assertEquals(0, data(doGet("/api/admin/posts", admin, Map.of("keyword", title))).path("total").asInt());

        // 管理端下架公示中信息（无认领）并通知发布者
        String title2 = "管理端下架测试-" + randomLetters(5);
        long postId2 = createPublishedPost(admin, alice, title2).path("id").asLong();
        long aliceUnread = unreadCount(alice);
        MvcResult offShelf = doPatch("/api/admin/posts/" + postId2 + "/off-shelf", admin,
                Map.of("auditRemark", "内容与事实不符，测试下架"));
        assertEquals(200, status(offShelf), responseText(offShelf));
        assertEquals("OFF_SHELF", data(offShelf).path("status").asText());
        assertEquals("内容与事实不符，测试下架", data(offShelf).path("auditRemark").asText());
        assertEquals(aliceUnread + 1, unreadCount(alice));
        assertEquals("POST_OFF_SHELF", latestNotification(alice).path("type").asText());
        assertEquals(404, status(doGet("/api/posts/" + postId2, null)));
        assertEquals(409, status(doPatch("/api/admin/posts/" + postId2 + "/off-shelf", admin, Map.of())),
                "已下架信息不可重复下架");

        assertEquals(403, status(doGet("/api/admin/posts", demo)));
        assertEquals(403, status(doPatch("/api/admin/posts/1/off-shelf", demo, Map.of())));
        assertEquals(403, status(doDelete("/api/admin/posts/1", demo)));
        assertEquals(400, status(doGet("/api/admin/posts?status=BAD", admin)));
    }

    private JsonNode findByTitle(JsonNode records, String keyword) {
        for (JsonNode record : records) {
            if (record.path("title").asText().contains(keyword)) {
                return record;
            }
        }
        return null;
    }
}
