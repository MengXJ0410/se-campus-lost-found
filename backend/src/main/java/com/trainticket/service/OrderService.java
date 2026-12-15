package com.trainticket.service;

import com.trainticket.common.BusinessException;
import com.trainticket.common.PageResult;
import com.trainticket.dto.CreateOrderRequest;
import com.trainticket.dto.OrderResponse;
import com.trainticket.dto.PassengerRequest;
import com.trainticket.dto.RefundPreviewResponse;
import com.trainticket.entity.OrderPassenger;
import com.trainticket.entity.RefundRecord;
import com.trainticket.entity.TicketInventory;
import com.trainticket.entity.TicketOrder;
import com.trainticket.entity.TrainSchedule;
import com.trainticket.enums.OrderStatus;
import com.trainticket.enums.PaymentMethod;
import com.trainticket.enums.ScheduleStatus;
import com.trainticket.mapper.OrderPassengerMapper;
import com.trainticket.mapper.RefundRecordMapper;
import com.trainticket.mapper.TicketInventoryMapper;
import com.trainticket.mapper.TicketOrderMapper;
import com.trainticket.mapper.TrainScheduleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 订单核心业务：下单锁库存、模拟支付、取消、退票及退款、管理端订单查询。
 *
 * <p>一致性设计：
 * <ul>
 *   <li>下单：悲观锁读取库存行后条件扣减，订单与乘车人写入同一事务，失败全部回滚。</li>
 *   <li>支付/取消/过期：均使用带原状态条件的 UPDATE 抢占状态迁移，只有一个操作能成功。</li>
 *   <li>退票：先用条件更新将 PAID 迁移为 REFUNDED，再写退票记录并恢复库存；
 *       refund_record.order_id 唯一约束作为重复退票的数据库兜底。</li>
 * </ul>
 */
@Slf4j
@Service
public class OrderService {

    private static final DateTimeFormatter NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final BigDecimal RATE_5 = new BigDecimal("0.05");
    private static final BigDecimal RATE_10 = new BigDecimal("0.10");
    private static final BigDecimal RATE_20 = new BigDecimal("0.20");

    private final TicketOrderMapper orderMapper;
    private final OrderPassengerMapper passengerMapper;
    private final TicketInventoryMapper inventoryMapper;
    private final TrainScheduleMapper scheduleMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final OrderExpiryService orderExpiryService;
    private final long payTimeoutMinutes;
    private final int maxTicketsPerOrder;

    public OrderService(TicketOrderMapper orderMapper,
                        OrderPassengerMapper passengerMapper,
                        TicketInventoryMapper inventoryMapper,
                        TrainScheduleMapper scheduleMapper,
                        RefundRecordMapper refundRecordMapper,
                        OrderExpiryService orderExpiryService,
                        @Value("${app.order.pay-timeout-minutes:30}") long payTimeoutMinutes,
                        @Value("${app.order.max-tickets-per-order:4}") int maxTicketsPerOrder) {
        this.orderMapper = orderMapper;
        this.passengerMapper = passengerMapper;
        this.inventoryMapper = inventoryMapper;
        this.scheduleMapper = scheduleMapper;
        this.refundRecordMapper = refundRecordMapper;
        this.orderExpiryService = orderExpiryService;
        this.payTimeoutMinutes = payTimeoutMinutes;
        this.maxTicketsPerOrder = maxTicketsPerOrder;
    }

    // ==================== 用户端 ====================

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        if (request.getPassengers() == null || request.getPassengers().isEmpty()) {
            throw BusinessException.badRequest("至少填写一位乘车人");
        }
        int quantity = request.getPassengers().size();
        if (quantity > maxTicketsPerOrder) {
            throw BusinessException.badRequest("每笔订单最多预订 " + maxTicketsPerOrder + " 张车票");
        }
        Set<String> idCards = new HashSet<>();
        List<OrderPassenger> passengers = new ArrayList<>();
        for (PassengerRequest p : request.getPassengers()) {
            String name = p.getPassengerName().trim();
            String idCard = p.getIdCard().trim().toUpperCase(Locale.ROOT);
            if (!idCards.add(idCard)) {
                throw BusinessException.badRequest("同一订单中不能包含重复乘车人");
            }
            OrderPassenger passenger = new OrderPassenger();
            passenger.setPassengerName(name);
            passenger.setIdCard(idCard);
            passengers.add(passenger);
        }

        TrainSchedule schedule = scheduleMapper.findById(request.getScheduleId());
        if (schedule == null) {
            throw BusinessException.notFound("发车计划不存在");
        }
        if (schedule.getStatus() != ScheduleStatus.OPEN) {
            throw BusinessException.badRequest("该车次当前不可预订");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!schedule.getDepartDatetime().isAfter(now)) {
            throw BusinessException.badRequest("该车次已发车，无法预订");
        }

        // 锁定库存行，确保读取到的票价与余票是最新且不会被并发修改
        TicketInventory inventory = inventoryMapper.findByIdForUpdate(request.getInventoryId());
        if (inventory == null || !schedule.getId().equals(inventory.getScheduleId())) {
            throw BusinessException.notFound("所选席别不存在或与车次不匹配");
        }
        int deducted = inventoryMapper.deductStock(inventory.getId(), quantity);
        if (deducted == 0) {
            throw BusinessException.conflict("余票不足，当前仅剩 " + inventory.getAvailableStock() + " 张");
        }

        BigDecimal unitPrice = inventory.getPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);

        TicketOrder order = new TicketOrder();
        order.setOrderNo(generateNo("TT"));
        order.setUserId(userId);
        order.setScheduleId(schedule.getId());
        order.setInventoryId(inventory.getId());
        order.setSeatType(inventory.getSeatType());
        order.setUnitPrice(unitPrice);
        order.setQuantity(quantity);
        order.setTotalAmount(totalAmount);
        order.setContactPhone(request.getContactPhone().trim());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setPayDeadline(now.plusMinutes(payTimeoutMinutes));
        order.setCreatedAt(now);
        order.setUpdatedAt(now);
        orderMapper.insert(order);

        for (OrderPassenger passenger : passengers) {
            passenger.setOrderId(order.getId());
        }
        passengerMapper.insertBatch(passengers);
        return assemble(orderMapper.findResponseById(order.getId()));
    }

    public OrderResponse getMyOrder(Long userId, Long orderId) {
        TicketOrder order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            // 若已超时则立即取消并释放库存；未超时此调用不产生任何变更
            orderExpiryService.expireOne(orderId);
        }
        return assemble(orderMapper.findResponseById(orderId));
    }

    public PageResult<OrderResponse> listMyOrders(Long userId, OrderStatus status, String keyword,
                                                  int page, int size) {
        expireDueOrders();
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = orderMapper.countResponses(userId, kw, status, null, null);
        int offset = (safePage - 1) * safeSize;
        List<OrderResponse> records = total == 0 ? List.of()
                : orderMapper.searchResponses(userId, kw, status, null, null, offset, safeSize);
        assembleList(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse payOrder(Long userId, Long orderId, PaymentMethod paymentMethod) {
        TicketOrder order = requireOwnedOrder(userId, orderId);
        if (paymentMethod == null) {
            throw BusinessException.badRequest("请选择支付方式");
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BusinessException.conflict("当前订单状态为【" + order.getStatus().getLabel() + "】，无法支付");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!order.getPayDeadline().isAfter(now)) {
            // 独立事务提交取消与库存释放，随后抛出冲突异常回滚外层事务
            orderExpiryService.expireOne(orderId);
            throw BusinessException.conflict("订单已超过支付时限，已自动取消");
        }
        int updated = orderMapper.markPaid(orderId, userId, paymentMethod, now, now);
        if (updated == 0) {
            throw BusinessException.conflict("订单状态已发生变化或已超过支付时限，请刷新后重试");
        }
        return assemble(orderMapper.findResponseById(orderId));
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse cancelMyOrder(Long userId, Long orderId) {
        TicketOrder order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BusinessException.conflict("仅待支付订单可以取消");
        }
        return doCancel(order);
    }

    public RefundPreviewResponse previewRefund(Long userId, Long orderId) {
        TicketOrder order = requireOwnedOrder(userId, orderId);
        return buildRefundPreview(order, LocalDateTime.now());
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse refundOrder(Long userId, Long orderId, String reason) {
        TicketOrder order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() == OrderStatus.REFUNDED) {
            throw BusinessException.conflict("该订单已退票，请勿重复退票");
        }
        if (order.getStatus() != OrderStatus.PAID) {
            throw BusinessException.conflict("仅已支付订单可以退票");
        }
        LocalDateTime now = LocalDateTime.now();
        RefundPreviewResponse preview = buildRefundPreview(order, now);
        if (!preview.isRefundable()) {
            throw BusinessException.conflict(preview.getMessage());
        }
        // 条件更新抢占状态迁移，防止并发重复退票
        int updated = orderMapper.markRefunded(orderId, userId, preview.getRefundAmount(),
                preview.getFeeAmount(), now);
        if (updated == 0) {
            throw BusinessException.conflict("订单状态已发生变化，请勿重复退票");
        }
        RefundRecord record = new RefundRecord();
        record.setRefundNo(generateNo("RF"));
        record.setOrderId(orderId);
        record.setUserId(userId);
        record.setRefundAmount(preview.getRefundAmount());
        record.setFeeAmount(preview.getFeeAmount());
        String finalReason = normalize(reason);
        record.setReason(finalReason == null ? "用户申请退票" : finalReason);
        record.setStatus("SUCCESS");
        record.setCreatedAt(now);
        refundRecordMapper.insert(record);
        inventoryMapper.restoreStock(order.getInventoryId(), order.getQuantity());
        return assemble(orderMapper.findResponseById(orderId));
    }

    // ==================== 管理端 ====================

    public PageResult<OrderResponse> listAdminOrders(String keyword, OrderStatus status,
                                                     LocalDate dateFrom, LocalDate dateTo,
                                                     int page, int size) {
        expireDueOrders();
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw BusinessException.badRequest("开始日期不能晚于结束日期");
        }
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String kw = normalize(keyword);
        long total = orderMapper.countResponses(null, kw, status, dateFrom, dateTo);
        int offset = (safePage - 1) * safeSize;
        List<OrderResponse> records = total == 0 ? List.of()
                : orderMapper.searchResponses(null, kw, status, dateFrom, dateTo, offset, safeSize);
        assembleList(records);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public OrderResponse getAdminOrder(Long orderId) {
        requireOrder(orderId);
        orderExpiryService.expireOne(orderId);
        return assemble(orderMapper.findResponseById(orderId));
    }

    @Transactional(rollbackFor = Exception.class)
    public OrderResponse adminCancelOrder(Long orderId) {
        TicketOrder order = requireOrder(orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw BusinessException.conflict("仅待支付订单可以由管理员取消");
        }
        return doCancel(order);
    }

    /**
     * 扫描并取消所有已超过支付时限的待支付订单。
     * 本方法本身不开启事务，每个订单由 OrderExpiryService 在独立事务中处理。
     */
    public int expireDueOrders() {
        List<Long> ids = orderMapper.findExpiredPendingIds(LocalDateTime.now(), 200);
        int expired = 0;
        for (Long id : ids) {
            try {
                if (orderExpiryService.expireOne(id)) {
                    expired++;
                }
            } catch (Exception ex) {
                log.warn("自动取消超时订单 {} 失败: {}", id, ex.getMessage());
            }
        }
        return expired;
    }

    // ==================== 内部辅助方法 ====================

    private OrderResponse doCancel(TicketOrder order) {
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.cancelIfPending(order.getId(), now);
        if (updated == 0) {
            throw BusinessException.conflict("订单状态已发生变化，请刷新后重试");
        }
        inventoryMapper.restoreStock(order.getInventoryId(), order.getQuantity());
        return assemble(orderMapper.findResponseById(order.getId()));
    }

    private RefundPreviewResponse buildRefundPreview(TicketOrder order, LocalDateTime now) {
        RefundPreviewResponse preview = new RefundPreviewResponse();
        preview.setTotalAmount(order.getTotalAmount());
        preview.setQuantity(order.getQuantity());
        preview.setRefundable(false);

        if (order.getStatus() == OrderStatus.REFUNDED) {
            preview.setMessage("该订单已退票，请勿重复退票");
            return preview;
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            preview.setMessage("订单已取消，无需退票");
            return preview;
        }
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            preview.setMessage("订单尚未支付，无需退票，可直接取消订单");
            return preview;
        }

        TrainSchedule schedule = scheduleMapper.findById(order.getScheduleId());
        if (schedule == null) {
            preview.setMessage("发车计划不存在，无法退票");
            return preview;
        }
        LocalDateTime depart = schedule.getDepartDatetime();
        if (!depart.isAfter(now)) {
            preview.setHoursBeforeDeparture(0);
            preview.setMessage("列车已发车，不支持退票");
            return preview;
        }
        Duration remaining = Duration.between(now, depart);
        preview.setHoursBeforeDeparture(Math.max(remaining.toMinutes() / 60, 0));
        if (remaining.compareTo(Duration.ofHours(2)) < 0) {
            preview.setMessage("距发车不足 2 小时，不支持退票");
            return preview;
        }
        BigDecimal rate;
        if (remaining.compareTo(Duration.ofHours(48)) >= 0) {
            rate = RATE_5;
        } else if (remaining.compareTo(Duration.ofHours(24)) >= 0) {
            rate = RATE_10;
        } else {
            rate = RATE_20;
        }
        BigDecimal total = order.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = total.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal refund = total.subtract(fee).setScale(2, RoundingMode.HALF_UP);
        preview.setRefundable(true);
        preview.setFeeRate(rate);
        preview.setFeeAmount(fee);
        preview.setRefundAmount(refund);
        preview.setMessage("距发车约 " + preview.getHoursBeforeDeparture() + " 小时，收取票面 "
                + rate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString() + "% 手续费");
        return preview;
    }

    private OrderResponse assemble(OrderResponse response) {
        if (response == null) {
            return null;
        }
        response.setPassengers(passengerMapper.findByOrderId(response.getId()));
        return response;
    }

    private void assembleList(List<OrderResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return;
        }
        List<Long> orderIds = responses.stream().map(OrderResponse::getId).toList();
        Map<Long, List<OrderPassenger>> grouped = passengerMapper.findByOrderIds(orderIds).stream()
                .collect(Collectors.groupingBy(OrderPassenger::getOrderId));
        for (OrderResponse response : responses) {
            response.setPassengers(grouped.getOrDefault(response.getId(), new ArrayList<>()));
        }
    }

    private TicketOrder requireOwnedOrder(Long userId, Long orderId) {
        TicketOrder order = orderMapper.findById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw BusinessException.notFound("订单不存在");
        }
        return order;
    }

    private TicketOrder requireOrder(Long orderId) {
        TicketOrder order = orderMapper.findById(orderId);
        if (order == null) {
            throw BusinessException.notFound("订单不存在");
        }
        return order;
    }

    private String generateNo(String prefix) {
        return prefix + NO_FORMATTER.format(LocalDateTime.now())
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
