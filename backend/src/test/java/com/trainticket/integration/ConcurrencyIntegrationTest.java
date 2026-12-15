package com.trainticket.integration;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.trainticket.common.BusinessException;
import com.trainticket.dto.CreateOrderRequest;
import com.trainticket.dto.PassengerRequest;
import com.trainticket.enums.PaymentMethod;
import com.trainticket.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * 高并发场景下的库存与订单状态一致性测试（真实 MySQL 事务与行锁）。
 */
class ConcurrencyIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private OrderService orderService;

    private CreateOrderRequest singleTicketRequest(long scheduleId, long inventoryId) {
        PassengerRequest passenger = new PassengerRequest();
        passenger.setPassengerName("并发测试");
        passenger.setIdCard("330102199005061234");
        CreateOrderRequest request = new CreateOrderRequest();
        request.setScheduleId(scheduleId);
        request.setInventoryId(inventoryId);
        request.setContactPhone(DEMO_PHONE);
        request.setPassengers(List.of(passenger));
        return request;
    }

    /**
     * 同时启动 taskCount 个任务，返回 [成功数, 409 冲突数, 其他异常数]。
     */
    private int[] runConcurrently(int taskCount, IntFunction<Callable<Integer>> actionFactory) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(taskCount);
        CountDownLatch ready = new CountDownLatch(taskCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> unexpected = new AtomicReference<>();
        List<Future<Integer>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < taskCount; i++) {
                final int index = i;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    try {
                        Integer result = actionFactory.apply(index).call();
                        return result == null ? 1 : result;
                    } catch (BusinessException ex) {
                        if (ex.getStatus() == 409) {
                            return 0;
                        }
                        unexpected.compareAndSet(null, ex);
                        return -1;
                    } catch (Throwable ex) {
                        unexpected.compareAndSet(null, ex);
                        return -1;
                    }
                }));
            }
            assertTrue(ready.await(10, TimeUnit.SECONDS), "并发任务未全部就绪");
            start.countDown();
            AtomicInteger success = new AtomicInteger();
            AtomicInteger conflict = new AtomicInteger();
            AtomicInteger other = new AtomicInteger();
            for (Future<Integer> future : futures) {
                int code = future.get(40, TimeUnit.SECONDS);
                if (code == 1) {
                    success.incrementAndGet();
                } else if (code == 0) {
                    conflict.incrementAndGet();
                } else {
                    other.incrementAndGet();
                }
            }
            if (other.get() > 0) {
                fail("并发测试出现非预期异常: " + (unexpected.get() == null ? "unknown" : unexpected.get().toString()));
            }
            return new int[]{success.get(), conflict.get(), other.get()};
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("20 个并发请求抢 5 张票：仅 5 单成功、不超售；并发重复退票仅 1 次成功、库存只恢复一次")
    void concurrentBookingAndRefundShouldKeepConsistency() throws Exception {
        String admin = adminToken();
        ObjectNode dedicated = createDedicatedSchedule(admin, "CT", 5, new BigDecimal("100.00"), 6);
        long scheduleId = dedicated.path("scheduleId").asLong();
        long inventoryId = dedicated.path("inventoryId").asLong();
        long userId = demoUserId();
        int total = totalStock(inventoryId);
        assertEquals(5, total);

        // 1. 20 个并发下单请求争抢 5 张库存
        int[] booking = runConcurrently(20, i -> () -> {
            orderService.createOrder(userId, singleTicketRequest(scheduleId, inventoryId));
            return 1;
        });
        assertEquals(5, booking[0], "库存为 5 时只能有 5 单创建成功");
        assertEquals(15, booking[1], "其余 15 单应因余票不足返回 409 冲突");
        assertEquals(0, availableStock(inventoryId), "售罄后可用库存应为 0，不能出现负数");
        Integer activeOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ticket_order WHERE inventory_id = ? AND status IN ('PENDING_PAYMENT','PAID')",
                Integer.class, inventoryId);
        Integer reservedTickets = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity),0) FROM ticket_order WHERE inventory_id = ? AND status IN ('PENDING_PAYMENT','PAID')",
                Integer.class, inventoryId);
        assertEquals(5, activeOrders);
        assertEquals(5, reservedTickets);
        assertEquals(total, reservedTickets + availableStock(inventoryId), "有效订单占用 + 可用库存应等于定员");

        // 2. 将 5 单全部支付
        List<Long> orderIds = jdbcTemplate.queryForList(
                "SELECT id FROM ticket_order WHERE inventory_id = ? AND status = 'PENDING_PAYMENT' ORDER BY id",
                Long.class, inventoryId);
        assertEquals(5, orderIds.size());
        for (Long orderId : orderIds) {
            orderService.payOrder(userId, orderId, PaymentMethod.ALIPAY);
            assertEquals("PAID", orderStatus(orderId));
        }
        assertEquals(0, availableStock(inventoryId));

        // 3. 同一订单 10 个并发退票请求：仅一次成功
        long refundOrderId = orderIds.get(0);
        int[] refund = runConcurrently(10, i -> () -> {
            orderService.refundOrder(userId, refundOrderId, "并发退票测试");
            return 1;
        });
        assertEquals(1, refund[0], "同一订单只能成功退票一次");
        assertEquals(9, refund[1], "其余退票请求应返回 409 冲突");
        assertEquals("REFUNDED", orderStatus(refundOrderId));
        assertEquals(1, availableStock(inventoryId), "5 张库存中 4 张仍被已支付订单占用，只剩 1 张；重复退票不得多次恢复库存");
        Integer refundRecords = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refund_record WHERE order_id = ?", Integer.class, refundOrderId);
        assertEquals(1, refundRecords, "退票记录应只有一条");

        // 4. 最后一个名额：支付与取消并发竞争，只能有一个成功
        Long lastOrderId = orderIdOf(createOrder(demoToken(), scheduleId, inventoryId, defaultPassengers(), DEMO_PHONE));
        assertEquals(0, availableStock(inventoryId));
        AtomicReference<Boolean> paySucceeded = new AtomicReference<>(false);
        AtomicReference<Boolean> cancelSucceeded = new AtomicReference<>(false);
        int[] payCancel = runConcurrently(2, i -> () -> {
            try {
                if (i == 0) {
                    orderService.payOrder(userId, lastOrderId, PaymentMethod.WECHAT);
                    paySucceeded.set(true);
                } else {
                    orderService.cancelMyOrder(userId, lastOrderId);
                    cancelSucceeded.set(true);
                }
                return 1;
            } catch (BusinessException ex) {
                if (ex.getStatus() == 409) {
                    return 0;
                }
                throw ex;
            }
        });
        assertEquals(1, payCancel[0], "支付与取消只能有一个成功");
        assertEquals(1, payCancel[1], "另一个操作应返回状态冲突");
        assertTrue(paySucceeded.get() ^ cancelSucceeded.get(), "支付成功与取消成功必须互斥");
        String finalStatus = orderStatus(lastOrderId);
        if ("PAID".equals(finalStatus)) {
            orderService.refundOrder(userId, lastOrderId, "并发竞态测试清理");
        } else {
            assertEquals("CANCELLED", finalStatus, "未支付成功时应为已取消状态");
        }

        // 5. 最终账实一致性校验
        Integer finalReserved = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity),0) FROM ticket_order WHERE inventory_id = ? AND status IN ('PENDING_PAYMENT','PAID')",
                Integer.class, inventoryId);
        assertEquals(total, finalReserved + availableStock(inventoryId),
                "所有并发操作结束后：有效订单占用 + 可用库存必须等于定员");
        assertNotNull(finalReserved);
    }
}
