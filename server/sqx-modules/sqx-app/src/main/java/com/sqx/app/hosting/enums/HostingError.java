package com.sqx.app.hosting.enums;

import com.sqx.common.core.enums.IErrorCode;



/**
 * Hosting Error 枚举。
 */
public enum HostingError implements IErrorCode {
    ROLE_NOT_MATCH(360001, "角色信息不匹配"),
    ROLE_NOT_FOUND(360002, "托管角色不存在"),
    STUDENT_NOT_FOUND(360003, "学生信息不存在"),
    ACCESS_DENIED(360004, "无权访问该数据"),
    CLASS_NOT_FOUND(360005, "班级信息不存在"),
    ATTENDANCE_EXISTS(360006, "当日考勤记录已存在"),
    LEAVE_TIME_INVALID(360007, "请假时间无效"),
    LEAVE_NOT_FOUND(360008, "请假单不存在"),
    LEAVE_ALREADY_APPROVED(360009, "请假单已审批"),
    PICKUP_NOT_FOUND(360010, "接送请求不存在"),
    HOMEWORK_NOT_FOUND(360011, "作业不存在"),
    HOMEWORK_DEADLINE_PASSED(360012, "作业已过截止时间"),
    BILL_NOT_FOUND(360013, "账单不存在"),
    BILL_ALREADY_PAID(360014, "账单已支付"),
    PAYMENT_NOT_FOUND(360015, "支付单不存在"),
    SESSION_NOT_FOUND(360016, "会话不存在"),
    INFO_NOT_FOUND(360017, "信息不存在"),
    GUARDIAN_NOT_AUTHORIZED(360018, "接送人未授权"),
    SUBMISSION_NOT_FOUND(360019, "作业提交不存在"),
    PHONE_NOT_TEACHER(360020, "该手机号未登记为教师，请联系管理员"),
    PHONE_NOT_PARENT(360021, "该手机号未登记为家长，请联系机构建档"),
    PARENT_NO_STUDENT(360022, "该手机号未绑定有效学员，请联系老师"),
    PARENT_NOT_ACTIVATED(360032, "家长账号尚未开通，请联系机构确认账号状态"),
    PARENT_BIND_DISABLED(360033, "学员由机构管理端录入，请联系老师或前台办理"),
    PHONE_ALREADY_USED(360023, "该手机号已被其他角色使用"),
    GRADE_NOT_FOUND(360024, "年级信息不存在"),
    GRADE_CAMPUS_MISMATCH(360025, "年级与校区不匹配"),
    CLASS_CAMPUS_MISMATCH(360026, "班级必须属于同一校区"),
    CLASS_ALREADY_HAS_TEACHER(360027, "该班级已绑定其他教师"),
    STUDENT_CLASS_EXISTS(360028, "该学员已绑定班级"),
    PICKUP_PHOTO_REQUIRED(360029, "教师确认接走需上传存档照片"),
    STUDENT_NOT_CHECKED_IN(360030, "学员尚未入托，无法接走"),
    CLASS_SCHEDULE_NOT_FOUND(360031, "班级课表未配置"),
    STUDENT_CLASS_NOT_FOUND(360035, "学员未绑定该班级");
    private final Integer code;
    private final String message;
    HostingError(Integer code, String message) { this.code = code; this.message = message; }
        /**
     * get Code
     */
public Integer getCode() { return code; }
        /**
     * get Message
     */
public String getMessage() { return message; }
}
