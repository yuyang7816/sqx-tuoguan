package com.sqx.app.hosting.constants;



/**
 * 托管模块 API 路径与通用常量。
 */
public class HostingConstant {
    public static final String HOSTING_APP_PREFIX = "/app/hosting";
    public static final String HOSTING_AUTH_PREFIX = HOSTING_APP_PREFIX + "/auth";
    public static final String HOSTING_PARENT_PREFIX = HOSTING_APP_PREFIX + "/parent";
    public static final String HOSTING_TEACHER_PREFIX = HOSTING_APP_PREFIX + "/teacher";
    public static final String HOSTING_CHAT_PREFIX = HOSTING_APP_PREFIX + "/chat";
    public static final String HOSTING_COMMON_PREFIX = HOSTING_APP_PREFIX + "/common";
    public static final String HOSTING_PAYMENT_PREFIX = HOSTING_APP_PREFIX + "/payment";
    public static final String HOSTING_ADMIN_PREFIX = "/admin/hosting";
    public static final Integer ROLE_PARENT = 1;
    public static final Integer ROLE_TEACHER = 2;
    public static final Integer STATUS_NORMAL = 1;
    public static final Integer STATUS_DISABLED = 2;

    /** 意见反馈 */
    public static final Integer FEEDBACK_CATEGORY_FEEDBACK = 1;
    /** 服务投诉 */
    public static final Integer FEEDBACK_CATEGORY_COMPLAINT = 2;
    /** 反馈/投诉待处理 */
    public static final Integer FEEDBACK_STATUS_PENDING = 0;

    /** 管理端消息类型：反馈 */
    public static final Integer ADMIN_MSG_STATE_FEEDBACK = 2;
    /** 管理端消息类型：投诉 */
    public static final Integer ADMIN_MSG_STATE_COMPLAINT = 3;
    /** 管理端消息类型：注销申请 */
    public static final Integer ADMIN_MSG_STATE_CANCEL = 4;
    /** 管理端消息类型：用户消息（站内通知） */
    public static final Integer ADMIN_MSG_STATE_USER_MSG = 5;

    /** 错题本选项字典 type 前缀，如 hosting_error_subject（历史，已切 hosting_config） */
    public static final String ERROR_BOOK_FIELD_PREFIX = "hosting_error_";
    /** 错题本字段注册表字典 type，用于排序/显示名覆盖 */
    public static final String ERROR_BOOK_FIELD_REGISTRY_TYPE = "hosting_error_field";

    /** 管理端配置类型：科目 */
    public static final String CONFIG_TYPE_SUBJECT = "subject";
    /** 管理端配置类型：年级 */
    public static final String CONFIG_TYPE_GRADE = "grade";
    /** 管理端配置类型：题型 */
    public static final String CONFIG_TYPE_QUESTION_TYPE = "questionType";
    /** 管理端配置类型：知识点 */
    public static final String CONFIG_TYPE_KNOWLEDGE = "knowledge";
    /** 管理端配置类型：错误原因 */
    public static final String CONFIG_TYPE_WRONG_REASON = "wrongReason";
    /** 管理端配置类型：来源 */
    public static final String CONFIG_TYPE_SOURCE = "source";
}
