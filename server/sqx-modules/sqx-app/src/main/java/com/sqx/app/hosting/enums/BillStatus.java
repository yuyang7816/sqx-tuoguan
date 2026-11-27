package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Bill Status 枚举。
 */
@Getter
public enum BillStatus {
    PENDING(1, "待支付"),
    PAYING(2, "支付中"),
    PAID(3, "已支付"),
    CANCELLED(4, "已取消"),
    REFUNDED(5, "已退款");
    private final Integer code;
    private final String desc;
    BillStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
