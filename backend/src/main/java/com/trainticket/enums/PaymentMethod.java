package com.trainticket.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PaymentMethod {
    ALIPAY("支付宝"),
    WECHAT("微信支付"),
    BANK_CARD("银行卡");

    private final String label;
}
