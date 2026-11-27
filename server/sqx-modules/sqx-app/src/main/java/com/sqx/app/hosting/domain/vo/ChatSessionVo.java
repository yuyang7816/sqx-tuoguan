package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聊天会话列表项。
 * 会话维度：同一家长 + 同一老师 = 1 条；学员仅作上下文展示。
 */
@Data
public class ChatSessionVo {
    @Schema(description = "会话ID")
    private Long sessionId;
    @Schema(description = "对方姓名")
    private String targetName;
    @Schema(description = "对方头像")
    private String targetAvatar;
    @Schema(description = "家长用户ID")
    private Long parentUserId;
    @Schema(description = "教师用户ID")
    private Long teacherUserId;
    @Schema(description = "最近关联学员ID（可选上下文）")
    private Long studentId;
    @Schema(description = "最近关联学员姓名")
    private String studentName;
    @Schema(description = "该家长名下相关学员姓名列表")
    private List<String> studentNames;
    @Schema(description = "学员姓名汇总，如 张三、李四")
    private String studentNamesText;
    @Schema(description = "最后一条消息")
    private String lastMessage;
    @Schema(description = "最后消息时间")
    private LocalDateTime lastMessageTime;
    @Schema(description = "未读数")
    private Integer unreadCount;
}
