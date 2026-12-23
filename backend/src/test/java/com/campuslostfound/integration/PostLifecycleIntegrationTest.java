package com.campuslostfound.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

/**
 * 信息发布、管理员审核、发布者编辑（含公示中直接改图）、下架/重新公示、违规下架与图片上传集成测试。
 */
class PostLifecycleIntegrationTest extends IntegrationTestSupport {

    private long createPendingPost(String token, String title) throws Exception {
        MvcResult created = doPost("/api/posts", token, defaultPostPayload(title));
        assertEquals(200, status(created), responseText(created));
        return data(created).path("id").asLong();
    }

    @Test
    @DisplayName("发布后进入待审核且不公开；管理员通过后公示并通知发布者；发布者可在公示中直接编辑替换图片")
    void publishReviewAndEditPublishedPost() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String title = "测试信息-" + randomLetters(5);
        MvcResult created = doPost("/api/posts", alice, defaultPostPayload(title));
        assertEquals(200, status(created), responseText(created));
        JsonNode post = data(created);
        long postId = post.path("id").asLong();
        assertEquals("PENDING_REVIEW", post.path("status").asText());
        assertTrue(post.path("coverImage").isNull(), "未上传图片时封面应为空");
        assertEquals(0, post.path("images").size());

        assertEquals(404, status(doGet("/api/posts/" + postId, null)), "待审核信息不应公开");
        MvcResult hiddenSearch = doGet("/api/posts?keyword=" + title, null);
        assertEquals(0, data(hiddenSearch).path("total").asInt());

        long unreadBefore = unreadCount(alice);
        MvcResult reviewed = doPost("/api/admin/posts/" + postId + "/review", admin, Map.of("approved", true));
        assertEquals(200, status(reviewed), responseText(reviewed));
        assertEquals("PUBLISHED", data(reviewed).path("status").asText());
        assertEquals(unreadBefore + 1, unreadCount(alice));
        assertEquals("POST_APPROVED", latestNotification(alice).path("type").asText());

        MvcResult publicDetail = doGet("/api/posts/" + postId, null);
        assertEquals(200, status(publicDetail));
        assertEquals("PUBLISHED", data(publicDetail).path("status").asText());

        // 公示中直接编辑：替换标题与真实图片，保存后立即生效，无需重新审核，状态保持 PUBLISHED
        String newTitle = title + "-已修改";
        Map<String, Object> update = postPayload("FOUND", newTitle, 2, 1,
                "已补充真实图片与更完整的物品描述，方便失主核对特征后提交认领申请。", "图书馆一楼大厅",
                List.of("/uploads/images/real-photo.jpg"));
        MvcResult updated = doPut("/api/my/posts/" + postId, alice, update);
        assertEquals(200, status(updated), responseText(updated));
        assertEquals("PUBLISHED", data(updated).path("status").asText());
        assertEquals(newTitle, data(updated).path("title").asText());
        assertEquals("/uploads/images/real-photo.jpg", data(updated).path("coverImage").asText());
        assertEquals(1, data(updated).path("images").size());

        MvcResult afterEdit = doGet("/api/posts/" + postId, null);
        assertEquals(200, status(afterEdit));
        assertEquals(newTitle, data(afterEdit).path("title").asText());
        assertEquals("/uploads/images/real-photo.jpg", data(afterEdit).path("coverImage").asText());

        // 发布者下架后公开不可见
        MvcResult offShelf = doPatch("/api/my/posts/" + postId + "/off-shelf", alice, null);
        assertEquals(200, status(offShelf), responseText(offShelf));
        assertEquals("OFF_SHELF", data(offShelf).path("status").asText());
        assertEquals(404, status(doGet("/api/posts/" + postId, null)));
    }

    @Test
    @DisplayName("驳回需填写备注；驳回后可编辑重新提交审核；自行下架且无管理员备注可重新公示")
    void rejectEditResubmitAndRelistFlow() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String title = "测试驳回流程-" + randomLetters(5);
        long postId = createPendingPost(alice, title);

        MvcResult rejectNoRemark = doPost("/api/admin/posts/" + postId + "/review", admin, Map.of("approved", false));
        assertEquals(400, status(rejectNoRemark));
        assertTrue(errorMessage(rejectNoRemark).contains("驳回时请填写审核备注"));

        Map<String, Object> reject = new HashMap<>();
        reject.put("approved", false);
        reject.put("auditRemark", "描述过于简略，请补充物品特征与具体地点");
        MvcResult rejected = doPost("/api/admin/posts/" + postId + "/review", admin, reject);
        assertEquals(200, status(rejected), responseText(rejected));
        assertEquals("REJECTED", data(rejected).path("status").asText());
        assertEquals("POST_REJECTED", latestNotification(alice).path("type").asText());
        // 已处于终态，不能重复审核
        assertEquals(409, status(doPost("/api/admin/posts/" + postId + "/review", admin, Map.of("approved", true))));

        assertEquals(200, status(doPut("/api/my/posts/" + postId, alice, defaultPostPayload(title + "（补充）"))));
        assertEquals("PENDING_REVIEW", postStatus(postId));
        assertEquals(200, status(doPost("/api/admin/posts/" + postId + "/review", admin, Map.of("approved", true))));
        assertEquals("PUBLISHED", postStatus(postId));

        assertEquals(200, status(doPatch("/api/my/posts/" + postId + "/off-shelf", alice, null)));
        assertEquals("OFF_SHELF", postStatus(postId));
        MvcResult relisted = doPatch("/api/my/posts/" + postId + "/relist", alice, null);
        assertEquals(200, status(relisted), responseText(relisted));
        assertEquals("PUBLISHED", data(relisted).path("status").asText());
        // 已公示的无管理员备注信息重复重新公示应冲突
        assertEquals(409, status(doPatch("/api/my/posts/" + postId + "/relist", alice, null)));
    }

    @Test
    @DisplayName("发布者下架公示中信息会关闭待审核认领并通知申请人；有认领记录的信息不可删除、不可被他人编辑")
    void offShelfShouldClosePendingClaimsAndProtectOwnership() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        String charlie = login("charlie", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "测试下架关闭认领-" + randomLetters(5)).path("id").asLong();

        long claimId = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        long bobUnreadBefore = unreadCount(bob);

        // 他人不能编辑或下架
        assertEquals(404, status(doPut("/api/my/posts/" + postId, charlie, defaultPostPayload("越权编辑"))));
        assertEquals(404, status(doPatch("/api/my/posts/" + postId + "/off-shelf", charlie, null)));

        MvcResult offShelf = doPatch("/api/my/posts/" + postId + "/off-shelf", alice, null);
        assertEquals(200, status(offShelf), responseText(offShelf));
        assertEquals("OFF_SHELF", data(offShelf).path("status").asText());
        assertEquals("REJECTED", claimStatus(claimId));
        assertEquals(bobUnreadBefore + 1, unreadCount(bob));
        JsonNode notification = latestNotification(bob);
        assertEquals("CLAIM_REJECTED", notification.path("type").asText());
        assertEquals("认领申请已关闭", notification.path("title").asText());

        // 已有认领记录：发布者与管理员均不可删除；被驳回商品需编辑后重新提交审核
        assertEquals(409, status(doDelete("/api/my/posts/" + postId, alice)));
        assertEquals(409, status(doDelete("/api/admin/posts/" + postId, admin)));
        assertEquals(200, status(doPut("/api/my/posts/" + postId, alice, defaultPostPayload("测试重新提交-" + randomLetters(4)))));
        assertEquals("PENDING_REVIEW", postStatus(postId));
    }

    @Test
    @DisplayName("管理员违规下架交接中信息：同步取消已通过认领并通知双方；管理员下架后不可直接重新公示")
    void adminOffShelfReservedPostShouldCancelApprovedClaim() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "测试违规下架-" + randomLetters(5)).path("id").asLong();
        long claimId = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        assertEquals(200, status(doPost("/api/claims/" + claimId + "/approve", alice, Map.of("approved", true))));
        assertEquals("RESERVED", postStatus(postId));

        long bobUnread = unreadCount(bob);
        long aliceUnread = unreadCount(alice);
        MvcResult offShelf = doPatch("/api/admin/posts/" + postId + "/off-shelf", admin,
                Map.of("auditRemark", "包含不实信息，测试违规下架"));
        assertEquals(200, status(offShelf), responseText(offShelf));
        assertEquals("OFF_SHELF", data(offShelf).path("status").asText());
        assertEquals("包含不实信息，测试违规下架", data(offShelf).path("auditRemark").asText());
        assertEquals("CANCELLED", claimStatus(claimId));
        assertEquals(bobUnread + 1, unreadCount(bob));
        assertEquals(aliceUnread + 1, unreadCount(alice));
        assertEquals("CLAIM_CANCELLED", latestNotification(bob).path("type").asText());
        assertEquals("POST_OFF_SHELF", latestNotification(alice).path("type").asText());

        MvcResult relistBlocked = doPatch("/api/my/posts/" + postId + "/relist", alice, null);
        assertEquals(409, status(relistBlocked));
        assertTrue(errorMessage(relistBlocked).contains("管理员下架"));
        // 发布者编辑后重新提交审核
        assertEquals(200, status(doPut("/api/my/posts/" + postId, alice, defaultPostPayload("已修改-" + randomLetters(4)))));
        assertEquals("PENDING_REVIEW", postStatus(postId));
        String auditRemark = jdbcTemplate.queryForObject("SELECT audit_remark FROM item_post WHERE id = ?", String.class, postId);
        assertEquals(null, auditRemark);
    }

    @Test
    @DisplayName("图片上传：校验魔数与大小、保存到本地上传目录并可被信息引用")
    void imageUploadShouldValidateAndStoreFile() throws Exception {
        String alice = login("alice", USER_PASSWORD);
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", png);

        MvcResult uploaded = mockMvc.perform(multipart("/api/files/images").file(file)
                .header("Authorization", "Bearer " + alice)).andReturn();
        assertEquals(200, status(uploaded), responseText(uploaded));
        String url = data(uploaded).path("url").asText();
        assertTrue(url.startsWith("/uploads/images/"));
        assertTrue(url.endsWith(".png"));
        String filename = url.substring(url.lastIndexOf('/') + 1);
        Path saved = Paths.get("../.local/test-uploads/images").resolve(filename).normalize();
        assertTrue(Files.exists(saved), "上传文件应保存到配置的上传目录: " + saved);

        Map<String, Object> payload = defaultPostPayload("带真实图片的信息-" + randomLetters(4));
        payload.put("imageUrls", List.of(url));
        MvcResult created = doPost("/api/posts", alice, payload);
        assertEquals(200, status(created), responseText(created));
        assertEquals(url, data(created).path("coverImage").asText());
        assertEquals(url, data(created).path("images").get(0).path("imageUrl").asText());

        MockMultipartFile fake = new MockMultipartFile("file", "fake.png", "image/png",
                "not an image".getBytes(StandardCharsets.UTF_8));
        MvcResult fakeResult = mockMvc.perform(multipart("/api/files/images").file(fake)
                .header("Authorization", "Bearer " + alice)).andReturn();
        assertEquals(400, status(fakeResult));

        MockMultipartFile anonFile = new MockMultipartFile("file", "photo.png", "image/png", png);
        MvcResult anonymous = mockMvc.perform(multipart("/api/files/images").file(anonFile)).andReturn();
        assertEquals(401, status(anonymous));

        // 非上传/非 http 图片地址应被拒绝
        Map<String, Object> badImagePayload = defaultPostPayload("非法图片地址-" + randomLetters(4));
        badImagePayload.put("imageUrls", List.of("/seed/default.svg"));
        assertEquals(400, status(doPost("/api/posts", alice, badImagePayload)));
        assertEquals(0, data(doPost("/api/posts", alice, defaultPostPayload("无图信息-" + randomLetters(4)))).path("images").size());
        assertFalse(url.isBlank());
    }
}
