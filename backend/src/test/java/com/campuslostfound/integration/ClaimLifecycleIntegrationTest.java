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
 * 认领申请完整闭环（提交、权限、审核、撤销、确认归还、自动驳回其他申请、通知）集成测试。
 */
class ClaimLifecycleIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("认领闭环：提交申请 -> 发布者通过 -> 线下交接 -> 确认归还完成，并产生站内通知")
    void fullClaimLifecycle() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        String charlie = login("charlie", USER_PASSWORD);
        String title = "认领闭环测试-" + randomLetters(5);
        JsonNode created = createPublishedPost(admin, alice, title);
        long postId = created.path("id").asLong();
        long aliceId = jdbcTemplate.queryForObject("SELECT id FROM sys_user WHERE username = 'alice'", Long.class);

        // 参数与业务校验
        Map<String, Object> shortProof = new HashMap<>();
        shortProof.put("postId", postId);
        shortProof.put("proofDescription", "太短");
        shortProof.put("contactPhone", "13734567890");
        assertEquals(400, status(doPost("/api/claims", bob, shortProof)));

        Map<String, Object> badPhone = new HashMap<>();
        badPhone.put("postId", postId);
        badPhone.put("proofDescription", defaultProof());
        badPhone.put("contactPhone", "12345");
        assertEquals(400, status(doPost("/api/claims", bob, badPhone)));

        assertEquals(400, status(createClaim(alice, postId, defaultProof(), "13923456789")), "不能认领自己发布的信息");
        assertEquals(404, status(createClaim(bob, 99999999L, defaultProof(), "13734567890")));

        long aliceUnreadBefore = unreadCount(alice);
        long claimId = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        assertEquals("PENDING", claimStatus(claimId));
        assertEquals(aliceUnreadBefore + 1, unreadCount(alice));
        JsonNode submittedNotice = latestNotification(alice);
        assertEquals("CLAIM_SUBMITTED", submittedNotice.path("type").asText());
        assertEquals(claimId, submittedNotice.path("relatedId").asLong());

        // 重复提交、越权读取与越权审核
        MvcResult duplicate = createClaim(bob, postId, defaultProof(), "13734567890");
        assertEquals(409, status(duplicate));
        assertTrue(errorMessage(duplicate).contains("请勿重复提交"));

        MvcResult bobDetail = doGet("/api/claims/" + claimId, bob);
        assertEquals(200, status(bobDetail), responseText(bobDetail));
        JsonNode claimData = data(bobDetail);
        assertEquals("PENDING", claimData.path("status").asText());
        assertEquals("待审核", claimData.path("statusLabel").asText());
        assertEquals(title, claimData.path("postTitle").asText());
        assertEquals("李思琪", claimData.path("publisherRealName").asText());
        assertEquals("王浩然", claimData.path("claimantRealName").asText());
        assertEquals("13734567890", claimData.path("contactPhone").asText());
        assertEquals("FOUND", claimData.path("postType").asText());

        assertEquals(200, status(doGet("/api/claims/" + claimId, alice)), "发布者也可查看自己收到的认领详情");
        assertEquals(404, status(doGet("/api/claims/" + claimId, charlie)), "无关用户不可查看认领详情");
        assertEquals(404, status(doPost("/api/claims/" + claimId + "/approve", bob, Map.of("approved", true))));
        assertEquals(404, status(doPost("/api/claims/" + claimId + "/approve", charlie, Map.of("approved", true))));
        assertEquals(404, status(doPost("/api/claims/" + claimId + "/reject", charlie,
                Map.of("approved", false, "reviewRemark", "越权驳回"))));
        assertEquals(404, status(doPost("/api/claims/" + claimId + "/complete", bob, Map.of())));

        MvcResult myClaimant = doGet("/api/claims?partyRole=CLAIMANT&postId=" + postId, bob);
        assertEquals(200, status(myClaimant));
        assertEquals(1, data(myClaimant).path("total").asInt());
        MvcResult myPublisher = doGet("/api/claims?partyRole=PUBLISHER&postId=" + postId, alice);
        assertEquals(1, data(myPublisher).path("total").asInt());
        assertEquals(0, data(doGet("/api/claims?partyRole=PUBLISHER&postId=" + postId, bob)).path("total").asInt());
        assertEquals(400, status(doGet("/api/claims?partyRole=OTHER", alice)));

        // 发布者通过申请：信息进入交接中，申请人收到通知，未通过前不能确认归还
        assertEquals(409, status(doPost("/api/claims/" + claimId + "/complete", alice, Map.of())), "待审核申请不能确认归还");
        long bobUnreadBefore = unreadCount(bob);
        Map<String, Object> approveBody = new HashMap<>();
        approveBody.put("approved", true);
        approveBody.put("reviewRemark", "特征核对一致，请今天下午到图书馆一楼服务台交接。");
        MvcResult approved = doPost("/api/claims/" + claimId + "/approve", alice, approveBody);
        assertEquals(200, status(approved), responseText(approved));
        assertEquals("APPROVED", data(approved).path("status").asText());
        assertEquals("待交接", data(approved).path("statusLabel").asText());
        assertEquals("RESERVED", postStatus(postId));
        assertEquals(bobUnreadBefore + 1, unreadCount(bob));
        assertEquals("CLAIM_APPROVED", latestNotification(bob).path("type").asText());
        // 再次审核/重复通过应冲突
        assertEquals(409, status(doPost("/api/claims/" + claimId + "/approve", alice, approveBody)));

        // 不能对交接中的信息提交新的认领
        assertEquals(400, status(createClaim(charlie, postId, defaultProof(), "13645678901")));

        // 发布者确认归还：认领与信息均变为完成，申请人收到完成通知
        long bobUnreadBeforeComplete = unreadCount(bob);
        MvcResult completed = doPost("/api/claims/" + claimId + "/complete", alice,
                Map.of("handoverRemark", "已在图书馆一楼服务台当面交接。"));
        assertEquals(200, status(completed), responseText(completed));
        assertEquals("COMPLETED", data(completed).path("status").asText());
        assertEquals("已完成", data(completed).path("statusLabel").asText());
        assertEquals("已在图书馆一楼服务台当面交接。", data(completed).path("handoverRemark").asText());
        assertEquals("COMPLETED", postStatus(postId));
        assertEquals(bobUnreadBeforeComplete + 1, unreadCount(bob));
        JsonNode completeNotice = latestNotification(bob);
        assertEquals("HANDOVER_COMPLETED", completeNotice.path("type").asText());
        assertEquals(0, completeNotice.path("isRead").asInt(), "新通知默认未读");

        // 已完成状态公开详情仍可查看，但不能再认领、编辑
        MvcResult publicDetail = doGet("/api/posts/" + postId, null);
        assertEquals(200, status(publicDetail));
        assertEquals("COMPLETED", data(publicDetail).path("status").asText());
        assertEquals(400, status(createClaim(charlie, postId, defaultProof(), "13645678901")));
        assertEquals(409, status(doPut("/api/my/posts/" + postId, alice, defaultPostPayload(title + "改"))));
        assertEquals(409, status(doPatch("/api/my/posts/" + postId + "/off-shelf", alice, null)));

        // 站内通知：单条已读与全部已读
        long noticeId = completeNotice.path("id").asLong();
        MvcResult marked = doPatch("/api/notifications/" + noticeId + "/read", bob, null);
        assertEquals(200, status(marked), responseText(marked));
        assertEquals(1, data(marked).path("isRead").asInt());
        assertEquals(404, status(doPatch("/api/notifications/" + noticeId + "/read", charlie, null)));
        long bobUnreadBeforeReadAll = unreadCount(bob);
        assertTrue(bobUnreadBeforeReadAll >= 0);
        MvcResult readAll = doPost("/api/notifications/read-all", bob, null);
        assertEquals(200, status(readAll));
        assertEquals(0, unreadCount(bob));
        assertTrue(data(doGet("/api/notifications?unreadOnly=true", bob)).path("total").asInt() == 0);
        assertEquals(aliceId, jdbcTemplate.queryForObject(
                "SELECT publisher_id FROM claim_application WHERE id = ?", Long.class, claimId));
    }

    @Test
    @DisplayName("通过一条申请时同一信息下其他待审核申请自动驳回并通知；已处理申请不可再操作")
    void approveOneShouldAutoRejectOtherPendingClaims() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        String charlie = login("charlie", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "并发审核自动驳回-" + randomLetters(5)).path("id").asLong();

        long bobClaim = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        long charlieClaim = createClaimAndGetId(charlie, postId, defaultProof(), "13645678901");

        long bobUnreadBefore = unreadCount(bob);
        MvcResult approved = doPost("/api/claims/" + charlieClaim + "/approve", alice,
                Map.of("approved", true, "reviewRemark", "与拾获物品特征一致"));
        assertEquals(200, status(approved), responseText(approved));
        assertEquals("APPROVED", claimStatus(charlieClaim));
        assertEquals("REJECTED", claimStatus(bobClaim));
        assertEquals("RESERVED", postStatus(postId));

        assertEquals(bobUnreadBefore + 1, unreadCount(bob));
        JsonNode bobNotice = latestNotification(bob);
        assertEquals("CLAIM_REJECTED", bobNotice.path("type").asText());
        assertEquals("认领申请未通过", bobNotice.path("title").asText());
        assertEquals(bobClaim, bobNotice.path("relatedId").asLong());
        assertTrue(jdbcTemplate.queryForObject(
                "SELECT review_remark FROM claim_application WHERE id = ?", String.class, bobClaim).contains("已有其他同学"));

        // 已自动驳回/已通过后都不能再通过或驳回
        assertEquals(409, status(doPost("/api/claims/" + bobClaim + "/approve", alice, Map.of("approved", true))));
        assertEquals(409, status(doPost("/api/claims/" + bobClaim + "/reject", alice,
                Map.of("approved", false, "reviewRemark", "重复操作"))));
        assertEquals(409, status(doPost("/api/claims/" + charlieClaim + "/reject", alice,
                Map.of("approved", false, "reviewRemark", "重复操作"))));
    }

    @Test
    @DisplayName("驳回需填写备注；被驳回或撤销后可重新申请；交接中撤销后信息回到公示中")
    void rejectAndCancelFlows() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "驳回与撤销测试-" + randomLetters(5)).path("id").asLong();

        long firstClaim = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        MvcResult rejectNoRemark = doPost("/api/claims/" + firstClaim + "/reject", alice, Map.of("approved", false));
        assertEquals(400, status(rejectNoRemark));
        assertTrue(errorMessage(rejectNoRemark).contains("驳回认领申请时请填写审核备注"));
        assertEquals(404, status(doPost("/api/claims/" + firstClaim + "/reject", bob,
                Map.of("approved", false, "reviewRemark", "非发布者"))), "非发布者驳回返回 404");

        long bobUnread = unreadCount(bob);
        MvcResult rejected = doPost("/api/claims/" + firstClaim + "/reject", alice,
                Map.of("approved", false, "reviewRemark", "请补充物品内侧的姓名贴细节后重新申请"));
        assertEquals(200, status(rejected), responseText(rejected));
        assertEquals("REJECTED", data(rejected).path("status").asText());
        assertEquals("已驳回", data(rejected).path("statusLabel").asText());
        assertEquals(bobUnread + 1, unreadCount(bob));
        assertEquals("CLAIM_REJECTED", latestNotification(bob).path("type").asText());
        assertEquals("PUBLISHED", postStatus(postId));

        // 驳回后可以重新提交申请
        long secondClaim = createClaimAndGetId(bob, postId, defaultProof() + "补充说明。", "13734567890");
        assertTrue(secondClaim != firstClaim);
        assertEquals("PENDING", claimStatus(secondClaim));

        // 撤销待审核申请
        long aliceUnread = unreadCount(alice);
        MvcResult cancelPending = doPost("/api/claims/" + secondClaim + "/cancel", bob,
                Map.of("reason", "已经在线下找到物品"));
        assertEquals(200, status(cancelPending), responseText(cancelPending));
        assertEquals("CANCELLED", data(cancelPending).path("status").asText());
        assertEquals("已撤销", data(cancelPending).path("statusLabel").asText());
        assertEquals("PUBLISHED", postStatus(postId));
        assertEquals(aliceUnread + 1, unreadCount(alice));
        assertEquals("CLAIM_CANCELLED", latestNotification(alice).path("type").asText());
        assertEquals(409, status(doPost("/api/claims/" + secondClaim + "/cancel", bob, Map.of())));
        assertEquals(404, status(doPost("/api/claims/" + secondClaim + "/cancel", alice, Map.of())));

        // 通过后于交接前撤销：信息从 RESERVED 回到 PUBLISHED，可被其他人再次认领
        long thirdClaim = createClaimAndGetId(bob, postId, defaultProof() + "第二次补充。", "13734567890");
        assertEquals(200, status(doPost("/api/claims/" + thirdClaim + "/approve", alice, Map.of("approved", true))));
        assertEquals("RESERVED", postStatus(postId));
        assertEquals(404, status(doPost("/api/claims/" + thirdClaim + "/complete", bob, Map.of())),
                "申请人不能确认归还");

        long aliceUnreadBeforeCancel = unreadCount(alice);
        MvcResult cancelApproved = doPost("/api/claims/" + thirdClaim + "/cancel", bob,
                Map.of("reason", "临时有事无法按时交接"));
        assertEquals(200, status(cancelApproved), responseText(cancelApproved));
        assertEquals("CANCELLED", data(cancelApproved).path("status").asText());
        assertEquals("PUBLISHED", postStatus(postId));
        assertEquals(aliceUnreadBeforeCancel + 1, unreadCount(alice));
        assertTrue(jdbcTemplate.queryForObject(
                "SELECT content FROM notification WHERE user_id = (SELECT id FROM sys_user WHERE username = 'alice') ORDER BY id DESC LIMIT 1",
                String.class).contains("重新公示"));

        String charlie = login("charlie", USER_PASSWORD);
        long newClaim = createClaimAndGetId(charlie, postId, defaultProof(), "13645678901");
        assertEquals("PENDING", claimStatus(newClaim), "交接中撤销后信息重新公示，其他同学可再次申请");

        // 已撤销申请不能再次通过
        assertEquals(409, status(doPost("/api/claims/" + firstClaim + "/approve", alice, Map.of("approved", true))));
    }

    @Test
    @DisplayName("管理端认领记录查询：按信息、状态、关键词筛选并支持分页，普通用户无权访问")
    void adminClaimQuery() throws Exception {
        String admin = adminToken();
        String demo = demoToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        String charlie = login("charlie", USER_PASSWORD);

        String title = "管理端认领查询-" + randomLetters(5);
        long postId = createPublishedPost(admin, alice, title).path("id").asLong();
        createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        createClaimAndGetId(charlie, postId, defaultProof(), "13645678901");

        MvcResult all = doGet("/api/admin/claims?page=1&size=20", admin);
        assertEquals(200, status(all), responseText(all));
        assertTrue(data(all).path("total").asInt() >= 2);
        for (JsonNode record : data(all).path("records")) {
            assertFalse(record.path("claimNo").asText().isBlank());
            assertFalse(record.path("postTitle").asText().isBlank());
            assertFalse(record.path("claimantRealName").asText().isBlank());
            assertFalse(record.path("publisherRealName").asText().isBlank());
        }

        MvcResult pending = doGet("/api/admin/claims?status=PENDING&size=50", admin);
        assertTrue(data(pending).path("total").asInt() >= 2);
        for (JsonNode record : data(pending).path("records")) {
            assertEquals("PENDING", record.path("status").asText());
        }

        MvcResult byPost = doGet("/api/admin/claims?postId=" + postId, admin);
        assertEquals(2, data(byPost).path("total").asInt());
        long claimId = data(byPost).path("records").get(0).path("id").asLong();
        MvcResult detail = doGet("/api/admin/claims/" + claimId, admin);
        assertEquals(200, status(detail));
        assertEquals(title, data(detail).path("postTitle").asText());
        assertTrue(data(detail).path("claimantRealName").asText().equals("王浩然")
                || data(detail).path("claimantRealName").asText().equals("陈雨桐"));
        assertEquals("李思琪", data(detail).path("publisherRealName").asText());
        assertEquals(404, status(doGet("/api/admin/claims/99999999", admin)));

        MvcResult paged = doGet("/api/admin/claims?page=1&size=2", admin);
        assertEquals(2, data(paged).path("records").size());
        assertEquals(2, data(paged).path("size").asInt());

        assertEquals(403, status(doGet("/api/admin/claims", demo)));
        assertEquals(403, status(doGet("/api/admin/claims/" + claimId, demo)));
        assertEquals(400, status(doGet("/api/admin/claims?status=UNKNOWN", admin)));
    }
}
