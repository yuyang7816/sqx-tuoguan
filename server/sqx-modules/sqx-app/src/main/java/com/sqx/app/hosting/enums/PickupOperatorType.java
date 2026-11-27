package com.sqx.app.hosting.enums;

import lombok.Getter;

/**
 * 接走操作方。
 */
@Getter
public enum PickupOperatorType {
    TEACHER(1, "教师"),
    PARENT(2, "家长");

    private final Integer code;
    private final String desc;

    PickupOperatorType(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
