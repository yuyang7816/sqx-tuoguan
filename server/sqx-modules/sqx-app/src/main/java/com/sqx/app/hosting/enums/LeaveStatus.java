package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Leave Status 枚举。
 */
@Getter
public enum LeaveStatus {
    PENDING(1, "待审批"),
    APPROVED(2, "已通过"),
    REJECTED(3, "已拒绝"),
    CANCELLED(4, "已取消");
    private final Integer code;
    private final String desc;
    LeaveStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
