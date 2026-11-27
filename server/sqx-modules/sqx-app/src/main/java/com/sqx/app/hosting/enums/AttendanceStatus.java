package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Attendance Status 枚举。
 */
@Getter
public enum AttendanceStatus {
    PENDING(1, "待签到"),
    CHECKED_IN(2, "已入托"),
    CHECKED_OUT(3, "已离校"),
    LEAVE(4, "请假中"),
    SICK_LEAVE(5, "病假"),
    ABSENT(6, "缺勤"),
    ABNORMAL(7, "异常");
    private final Integer code;
    private final String desc;
    AttendanceStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
