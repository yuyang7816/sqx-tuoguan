package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Leave Type 枚举。
 */
@Getter
public enum LeaveType {
    PERSONAL(1, "事假"),
    SICK(2, "病假"),
    OTHER(3, "其他");
    private final Integer code;
    private final String desc;
    LeaveType(Integer code, String desc) { this.code = code; this.desc = desc; }
}
