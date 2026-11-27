package com.sqx.app.hosting.enums;

import lombok.Getter;

/**
 * 学员每日事件类型。
 */
@Getter
public enum AttendanceEventType {
    CHECK_IN("check_in", "签到入托"),
    CHECK_OUT("check_out", "确认离校"),
    LEAVE_APPLY("leave_apply", "请假申请"),
    LEAVE_APPROVE("leave_approve", "请假通过"),
    LEAVE_REJECT("leave_reject", "请假拒绝"),
    TEACHER_LEAVE("teacher_leave", "教师登记请假"),
    ABSENT("absent", "缺勤"),
    OVERTIME("overtime", "接走超时"),
    PICKUP("pickup", "接走确认"),
    PAYMENT("payment", "缴费成功");

    private final String code;
    private final String desc;

    AttendanceEventType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
