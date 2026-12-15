package com.trainticket.controller;

import com.trainticket.common.ApiResponse;
import com.trainticket.common.PageResult;
import com.trainticket.dto.CreateOrderRequest;
import com.trainticket.dto.OrderResponse;
import com.trainticket.dto.PayOrderRequest;
import com.trainticket.dto.RefundPreviewResponse;
import com.trainticket.dto.RefundRequest;
import com.trainticket.enums.OrderStatus;
import com.trainticket.security.AuthUser;
import com.trainticket.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ApiResponse<OrderResponse> create(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.success("订单创建成功，请在 30 分钟内完成支付", orderService.createOrder(user.id(), request));
    }

    @GetMapping
    public ApiResponse<PageResult<OrderResponse>> list(@AuthenticationPrincipal AuthUser user,
                                                       @RequestParam(required = false) OrderStatus status,
                                                       @RequestParam(required = false) String keyword,
                                                       @RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(orderService.listMyOrders(user.id(), status, keyword, page, size));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderResponse> detail(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId) {
        return ApiResponse.success(orderService.getMyOrder(user.id(), orderId));
    }

    @PostMapping("/{orderId}/pay")
    public ApiResponse<OrderResponse> pay(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId,
                                          @Valid @RequestBody PayOrderRequest request) {
        return ApiResponse.success("支付成功", orderService.payOrder(user.id(), orderId, request.getPaymentMethod()));
    }

    @PostMapping("/{orderId}/cancel")
    public ApiResponse<OrderResponse> cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId) {
        return ApiResponse.success("订单已取消", orderService.cancelMyOrder(user.id(), orderId));
    }

    @GetMapping("/{orderId}/refund-preview")
    public ApiResponse<RefundPreviewResponse> refundPreview(@AuthenticationPrincipal AuthUser user,
                                                            @PathVariable Long orderId) {
        return ApiResponse.success(orderService.previewRefund(user.id(), orderId));
    }

    @PostMapping("/{orderId}/refund")
    public ApiResponse<OrderResponse> refund(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId,
                                             @Valid @RequestBody(required = false) RefundRequest request) {
        String reason = request == null ? null : request.getReason();
        return ApiResponse.success("退票成功，退款已原路退回（模拟）", orderService.refundOrder(user.id(), orderId, reason));
    }
}
