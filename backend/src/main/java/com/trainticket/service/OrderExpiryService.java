package com.trainticket.service;

import com.trainticket.entity.TicketOrder;
import com.trainticket.mapper.TicketInventoryMapper;
import com.trainticket.mapper.TicketOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 单个超时未支付订单的过期处理，独立事务提交，避免被调用方事务回滚。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderExpiryService {

    private final TicketOrderMapper orderMapper;
    private final TicketInventoryMapper inventoryMapper;

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean expireOne(Long orderId) {
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.cancelIfExpired(orderId, now);
        if (updated == 0) {
            return false;
        }
        TicketOrder order = orderMapper.findById(orderId);
        if (order == null) {
            throw new IllegalStateException("订单不存在: " + orderId);
        }
        inventoryMapper.restoreStock(order.getInventoryId(), order.getQuantity());
        log.info("订单 {} 超过支付时限，已自动取消并释放库存 {} 张", order.getOrderNo(), order.getQuantity());
        return true;
    }
}
