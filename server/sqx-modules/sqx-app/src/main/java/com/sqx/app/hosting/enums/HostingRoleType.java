package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Hosting Role Type 枚举。
 */
@Getter
public enum HostingRoleType {
    PARENT(1, "家长"),
    TEACHER(2, "教师");
    private final Integer code;
    private final String desc;
    HostingRoleType(Integer code, String desc) { this.code = code; this.desc = desc; }
        /**
     * from Code
     */
public static HostingRoleType fromCode(Integer code) {
        for (HostingRoleType t : values()) {
            if (t.code.equals(code)) return t;
        }
        return null;
    }
}
