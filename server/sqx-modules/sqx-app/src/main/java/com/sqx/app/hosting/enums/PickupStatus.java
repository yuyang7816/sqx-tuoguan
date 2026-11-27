package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Pickup Status 枚举。
 */
@Getter
public enum PickupStatus {
    PENDING(1, "待接送"),
    VERIFIED(2, "已核验"),
    REJECTED(3, "已拒绝"),
    EXPIRED(4, "已过期");
    private final Integer code;
    private final String desc;
    PickupStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
