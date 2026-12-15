package com.trainticket.unit;

import com.trainticket.common.BusinessException;
import com.trainticket.dto.RefundPreviewResponse;
import com.trainticket.entity.TicketOrder;
import com.trainticket.entity.TrainSchedule;
import com.trainticket.enums.OrderStatus;
import com.trainticket.mapper.OrderPassengerMapper;
import com.trainticket.mapper.RefundRecordMapper;
import com.trainticket.mapper.TicketInventoryMapper;
import com.trainticket.mapper.TicketOrderMapper;
import com.trainticket.mapper.TrainScheduleMapper;
import com.trainticket.service.OrderExpiryService;
import com.trainticket.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 退票手续费阶梯与退票预览逻辑的单元测试。
 */
@ExtendWith(MockitoExtension.class)
class OrderRefundPolicyTest {

    @Mock
    private TicketOrderMapper orderMapper;
    @Mock
    private OrderPassengerMapper passengerMapper;
    @Mock
    private TicketInventoryMapper inventoryMapper;
    @Mock
    private TrainScheduleMapper scheduleMapper;
    @Mock
    private RefundRecordMapper refundRecordMapper;
    @Mock
    private OrderExpiryService orderExpiryService;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderMapper, passengerMapper, inventoryMapper, scheduleMapper,
                refundRecordMapper, orderExpiryService, 30, 4);
    }

    private TicketOrder order(OrderStatus status) {
        TicketOrder order = new TicketOrder();
        order.setId(10L);
        order.setUserId(1L);
        order.setScheduleId(20L);
        order.setInventoryId(30L);
        order.setQuantity(2);
        order.setUnitPrice(new BigDecimal("50.00"));
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setStatus(status);
        return order;
    }

    private TrainSchedule scheduleDeparting(LocalDateTime depart) {
        TrainSchedule schedule = new TrainSchedule();
        schedule.setId(20L);
        schedule.setDepartDatetime(depart);
        schedule.setArriveDatetime(depart.plusHours(2));
        return schedule;
    }

    private void stub(TicketOrder order, LocalDateTime depart) {
        when(orderMapper.findById(10L)).thenReturn(order);
        when(scheduleMapper.findById(20L)).thenReturn(scheduleDeparting(depart));
    }

    @Test
    @DisplayName("距发车 48 小时以上：收取 5% 手续费")
    void shouldChargeFivePercentWhenMoreThan48Hours() {
        stub(order(OrderStatus.PAID), LocalDateTime.now().plusHours(72));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertTrue(preview.isRefundable());
        assertEquals(new BigDecimal("0.05"), preview.getFeeRate());
        assertEquals(new BigDecimal("5.00"), preview.getFeeAmount());
        assertEquals(new BigDecimal("95.00"), preview.getRefundAmount());
        assertEquals(2, preview.getQuantity());
        assertEquals(new BigDecimal("100.00"), preview.getTotalAmount());
    }

    @Test
    @DisplayName("距发车 24-48 小时：收取 10% 手续费")
    void shouldChargeTenPercentBetween24And48Hours() {
        stub(order(OrderStatus.PAID), LocalDateTime.now().plusHours(36));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertTrue(preview.isRefundable());
        assertEquals(new BigDecimal("0.10"), preview.getFeeRate());
        assertEquals(new BigDecimal("10.00"), preview.getFeeAmount());
        assertEquals(new BigDecimal("90.00"), preview.getRefundAmount());
    }

    @Test
    @DisplayName("距发车 2-24 小时：收取 20% 手续费")
    void shouldChargeTwentyPercentBetween2And24Hours() {
        stub(order(OrderStatus.PAID), LocalDateTime.now().plusHours(10));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertTrue(preview.isRefundable());
        assertEquals(new BigDecimal("0.20"), preview.getFeeRate());
        assertEquals(new BigDecimal("20.00"), preview.getFeeAmount());
        assertEquals(new BigDecimal("80.00"), preview.getRefundAmount());
    }

    @Test
    @DisplayName("距发车不足 2 小时：不可退票")
    void shouldRejectRefundWithinTwoHours() {
        stub(order(OrderStatus.PAID), LocalDateTime.now().plusMinutes(90));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertFalse(preview.isRefundable());
        assertTrue(preview.getMessage().contains("不足 2 小时"));
    }

    @Test
    @DisplayName("列车已发车：不可退票")
    void shouldRejectRefundAfterDeparture() {
        stub(order(OrderStatus.PAID), LocalDateTime.now().minusMinutes(5));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertFalse(preview.isRefundable());
        assertTrue(preview.getMessage().contains("已发车"));
    }

    @Test
    @DisplayName("已退票订单再次预览：提示请勿重复退票")
    void shouldRejectDuplicateRefundPreview() {
        when(orderMapper.findById(10L)).thenReturn(order(OrderStatus.REFUNDED));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertFalse(preview.isRefundable());
        assertTrue(preview.getMessage().contains("请勿重复退票"));
        verifyNoInteractions(scheduleMapper);
    }

    @Test
    @DisplayName("待支付订单：提示无需退票")
    void shouldRejectPreviewForPendingOrder() {
        when(orderMapper.findById(10L)).thenReturn(order(OrderStatus.PENDING_PAYMENT));
        RefundPreviewResponse preview = orderService.previewRefund(1L, 10L);
        assertFalse(preview.isRefundable());
        assertTrue(preview.getMessage().contains("尚未支付"));
        verifyNoInteractions(scheduleMapper);
    }

    @Test
    @DisplayName("其他用户的订单：返回 404 业务异常，避免泄露订单存在性")
    void shouldHideOtherUsersOrder() {
        when(orderMapper.findById(10L)).thenReturn(order(OrderStatus.PAID));
        BusinessException ex = assertThrows(BusinessException.class, () -> orderService.previewRefund(999L, 10L));
        assertEquals(404, ex.getStatus());
        assertTrue(ex.getMessage().contains("订单不存在"));
        verifyNoInteractions(scheduleMapper);
    }
}
