package com.sqx.app.hosting.enums;

import lombok.Getter;

/**
 * 学员统一状态（教师端/家长端展示）。
 */
@Getter
public enum StudentStatus {
    NOT_ENROLLED(11, "未入托"),
    UNPAID(10, "未缴费"),
    PENDING_CHECKIN(20, "待签到"),
    CHECKED_IN(21, "在校"),
    CHECKED_OUT(22, "已离校"),
    LEAVE_PENDING(30, "请假申请中"),
    ON_LEAVE(31, "请假中"),
    ABSENT(40, "缺勤"),
    OVERTIME(50, "超时待接");

    private final Integer code;
    private final String desc;

    StudentStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static String descOf(Integer code) {
        if (code == null) {
            return "";
        }
        for (StudentStatus item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "";
    }
}
