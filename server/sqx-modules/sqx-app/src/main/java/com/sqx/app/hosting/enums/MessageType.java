package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Message Type 枚举。
 */
@Getter
public enum MessageType {
    SYSTEM("system", "系统通知"),
    ATTENDANCE("attendance", "考勤播报"),
    LEAVE("leave", "请假通知"),
    HOMEWORK("homework", "作业通知"),
    ERRORBOOK("errorbook", "错题通知"),
    PAYMENT("payment", "缴费通知"),
    CHAT("chat", "聊天消息"),
    NOTICE("notice", "通知公告"),
    PICKUP("pickup", "接送通知");
    private final String code;
    private final String desc;
    MessageType(String code, String desc) { this.code = code; this.desc = desc; }
}
