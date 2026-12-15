package com.trainticket.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时扫描超时未支付订单。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryTask {

    private final OrderService orderService;

    @Value("${app.expiry.scan-enabled:true}")
    private boolean enabled;

    @Scheduled(fixedDelayString = "${app.expiry.scan-interval-ms:15000}")
    public void expireOrders() {
        if (!enabled) {
            return;
        }
        int count = orderService.expireDueOrders();
        if (count > 0) {
            log.info("定时任务自动取消超时订单 {} 笔", count);
        }
    }
}
