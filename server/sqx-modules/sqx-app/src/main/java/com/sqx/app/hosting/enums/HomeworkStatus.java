package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Homework Status 枚举。
 */
@Getter
public enum HomeworkStatus {
    DRAFT(1, "草稿"),
    IN_PROGRESS(2, "进行中"),
    ENDED(3, "已结束"),
    NOT_SUBMITTED(10, "未提交"),
    SUBMITTED(11, "已提交"),
    REVIEWED(12, "已批改"),
    LATE_SUBMITTED(13, "补交");
    private final Integer code;
    private final String desc;
    HomeworkStatus(Integer code, String desc) { this.code = code; this.desc = desc; }
}
