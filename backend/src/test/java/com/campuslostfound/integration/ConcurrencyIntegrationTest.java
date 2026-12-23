package com.campuslostfound.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 并发一致性集成测试：验证同一信息下重复认领、并发审核、完成后撤销/确认归还竞态以及下架与通过竞态，
 * 在真实 MySQL 行锁 + 事务下不会产生脏状态或死锁异常。
 */
class ConcurrencyIntegrationTest extends IntegrationTestSupport {

    private record HttpResult(int status, String body) {
    }

    private List<HttpResult> runConcurrently(List<Callable<MvcResult>> actions) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(actions.size());
        CountDownLatch ready = new CountDownLatch(actions.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<HttpResult>> futures = new ArrayList<>();
            for (Callable<MvcResult> action : actions) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    MvcResult result = action.call();
                    return new HttpResult(status(result), responseText(result));
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发线程未就绪");
            start.countDown();
            List<HttpResult> results = new ArrayList<>();
            for (Future<HttpResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private long countStatuses(List<HttpResult> results, int httpStatus) {
        return results.stream().filter(r -> r.status() == httpStatus).count();
    }

    @Test
    @DisplayName("同一用户并发重复提交认领申请：仅一条成功，另一条返回 409，不产生重复申请")
    void concurrentDuplicateClaimShouldCreateOnlyOne() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "并发重复认领-" + randomLetters(5)).path("id").asLong();

        List<HttpResult> results = runConcurrently(List.of(
                () -> createClaim(bob, postId, defaultProof(), "13734567890"),
                () -> createClaim(bob, postId, defaultProof(), "13734567890")));

        assertEquals(1, countStatuses(results, 200), "并发重复提交只应成功一次: " + results);
        assertEquals(1, countStatuses(results, 409), "另一次应返回 409: " + results);
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM claim_application WHERE post_id = ? AND claimant_id = "
                        + "(SELECT id FROM sys_user WHERE username = 'bobby')", Integer.class, postId);
        assertEquals(1, count);
        assertEquals("PUBLISHED", postStatus(postId));
        assertEquals(List.of("PENDING"), claimStatusesOfPost(postId));
    }

    @Test
    @DisplayName("发布者并发通过同一信息下的两条申请：仅一条通过，另一条被自动驳回/409，信息进入交接中")
    void concurrentApproveShouldPassOnlyOne() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        String charlie = login("charlie", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "并发审核-" + randomLetters(5)).path("id").asLong();
        long bobClaim = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
        long charlieClaim = createClaimAndGetId(charlie, postId, defaultProof(), "13645678901");

        List<HttpResult> results = runConcurrently(List.of(
                () -> doPost("/api/claims/" + bobClaim + "/approve", alice, Map.of("approved", true)),
                () -> doPost("/api/claims/" + charlieClaim + "/approve", alice, Map.of("approved", true))));

        assertEquals(1, countStatuses(results, 200), "并发审核只能有一条成功: " + results);
        assertEquals(1, countStatuses(results, 409), "另一条应为业务冲突而非 500/死锁: " + results);
        assertEquals("RESERVED", postStatus(postId));
        List<String> statuses = claimStatusesOfPost(postId);
        assertEquals(1, statuses.stream().filter("APPROVED"::equals).count(), "仅一条应为 APPROVED: " + statuses);
        assertEquals(1, statuses.stream().filter("REJECTED"::equals).count(), "另一条应自动驳回: " + statuses);
        String approvedClaimNo = jdbcTemplate.queryForObject(
                "SELECT claim_no FROM claim_application WHERE post_id = ? AND status = 'APPROVED'", String.class, postId);
        assertTrue(approvedClaimNo.startsWith("CLM"));
    }

    @Test
    @DisplayName("交接中并发 发布者确认归还 vs 申请人撤销：结果为确定的二选一，不会出现状态错配")
    void concurrentCompleteVsCancelShouldBeConsistent() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        for (int round = 0; round < 3; round++) {
            long postId = createPublishedPost(admin, alice, "并发完成撤销-" + randomLetters(5)).path("id").asLong();
            long claimId = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");
            assertEquals(200, status(doPost("/api/claims/" + claimId + "/approve", alice, Map.of("approved", true))));
            assertEquals("RESERVED", postStatus(postId));

            List<HttpResult> results = runConcurrently(List.of(
                    () -> doPost("/api/claims/" + claimId + "/complete", alice,
                            Map.of("handoverRemark", "并发测试交接完成")),
                    () -> doPost("/api/claims/" + claimId + "/cancel", bob,
                            Map.of("reason", "并发测试撤销申请"))));

            assertEquals(1, countStatuses(results, 200), "仅一方应成功: " + results);
            assertEquals(1, countStatuses(results, 409), "另一方应为冲突: " + results);
            String claimResult = claimStatus(claimId);
            String postResult = postStatus(postId);
            if ("COMPLETED".equals(claimResult)) {
                assertEquals("COMPLETED", postResult, "确认归还成功后信息应完成");
            } else {
                assertEquals("CANCELLED", claimResult, "撤销成功后认领应取消");
                assertEquals("PUBLISHED", postResult, "交接中撤销后信息应重新公示");
            }
        }
    }

    @Test
    @DisplayName("管理员违规下架 vs 发布者通过认领并发：最终信息必为下架，不存在仍处于待交接的认领")
    void concurrentAdminOffShelfVsApproveShouldLeaveNoActiveClaim() throws Exception {
        String admin = adminToken();
        String alice = login("alice", USER_PASSWORD);
        String bob = login("bobby", USER_PASSWORD);
        long postId = createPublishedPost(admin, alice, "并发下架审核-" + randomLetters(5)).path("id").asLong();
        long claimId = createClaimAndGetId(bob, postId, defaultProof(), "13734567890");

        List<HttpResult> results = runConcurrently(List.of(
                () -> doPost("/api/claims/" + claimId + "/approve", alice, Map.of("approved", true)),
                () -> doPatch("/api/admin/posts/" + postId + "/off-shelf", admin,
                        Map.of("auditRemark", "并发测试违规下架"))));

        for (HttpResult result : results) {
            assertTrue(result.status() == 200 || result.status() == 409,
                    "并发下架/审核不应出现 500 或死锁: " + result);
        }
        assertTrue(countStatuses(results, 200) >= 1, "至少下架或审核之一应成功: " + results);
        assertEquals("OFF_SHELF", postStatus(postId));
        String claimResult = claimStatus(claimId);
        assertTrue("CANCELLED".equals(claimResult) || "REJECTED".equals(claimResult),
                "下架后认领申请不能停留在 APPROVED/PENDING，实际为: " + claimResult);
        String remark = jdbcTemplate.queryForObject(
                "SELECT audit_remark FROM item_post WHERE id = ?", String.class, postId);
        assertTrue(remark != null && remark.contains("并发测试违规下架"));
    }
}
