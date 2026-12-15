package com.trainticket.mapper;

import com.trainticket.dto.OrderResponse;
import com.trainticket.entity.TicketOrder;
import com.trainticket.enums.OrderStatus;
import com.trainticket.enums.PaymentMethod;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TicketOrderMapper {

    int insert(TicketOrder order);

    TicketOrder findById(Long id);

    OrderResponse findResponseById(Long id);

    List<OrderResponse> searchResponses(@Param("userId") Long userId,
                                        @Param("keyword") String keyword,
                                        @Param("status") OrderStatus status,
                                        @Param("dateFrom") LocalDate dateFrom,
                                        @Param("dateTo") LocalDate dateTo,
                                        @Param("offset") int offset, @Param("size") int size);

    long countResponses(@Param("userId") Long userId,
                        @Param("keyword") String keyword,
                        @Param("status") OrderStatus status,
                        @Param("dateFrom") LocalDate dateFrom,
                        @Param("dateTo") LocalDate dateTo);

    /**
     * 支付：仅当订单属于该用户、状态为待支付且未超过支付截止时间时才成功。
     */
    int markPaid(@Param("id") Long id, @Param("userId") Long userId,
                 @Param("paymentMethod") PaymentMethod paymentMethod,
                 @Param("payTime") LocalDateTime payTime, @Param("now") LocalDateTime now);

    /**
     * 取消待支付订单（条件更新，防止与支付/其他取消操作并发冲突）。
     */
    int cancelIfPending(@Param("id") Long id, @Param("cancelTime") LocalDateTime cancelTime);

    /**
     * 仅取消已超过支付截止时间的待支付订单。
     */
    int cancelIfExpired(@Param("id") Long id, @Param("now") LocalDateTime now);

    int markRefunded(@Param("id") Long id, @Param("userId") Long userId,
                     @Param("refundAmount") BigDecimal refundAmount, @Param("refundFee") BigDecimal refundFee,
                     @Param("refundTime") LocalDateTime refundTime);

    List<Long> findExpiredPendingIds(@Param("now") LocalDateTime now, @Param("limit") int limit);

    long sumReservedByInventoryId(Long inventoryId);

    long countActiveByScheduleId(Long scheduleId);

    long countByScheduleId(Long scheduleId);
}
