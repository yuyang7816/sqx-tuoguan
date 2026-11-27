package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Payment Status 枚举。
 */
@Getter
public enum PaymentStatus {
    PENDING(1, "待支付"),
    PAYING(2, "支付中"),
    SUCCESS(3, "支付成功"),
    FAILED(4, "支付失败"),
    CANCELLED(5, "已取消"),
    REFUNDED(6, "已退款");
    private final Integer code;
    private final String desc;
    PaymentStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
