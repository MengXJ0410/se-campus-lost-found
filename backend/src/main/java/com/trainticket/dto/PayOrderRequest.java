package com.trainticket.dto;

import com.trainticket.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PayOrderRequest {

    @NotNull(message = "请选择支付方式")
    private PaymentMethod paymentMethod;
}
