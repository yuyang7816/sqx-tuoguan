package com.sqx.app.hosting.enums;

import lombok.Getter;

/**
 * 班级启用状态。
 */
@Getter
public enum ClassStatus {
    ENABLED(1, "启用"),
    DISABLED(2, "停用");

    private final Integer code;
    private final String desc;

    ClassStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
