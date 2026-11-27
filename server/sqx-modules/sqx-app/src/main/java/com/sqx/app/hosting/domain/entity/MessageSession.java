package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 聊天会话，对应数据表 `message_session`。
 */
@Getter
@Setter
@TableName("message_session")
@Schema(name = "MessageSession", description = "聊天会话")
public class MessageSession implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会话类型")
    @TableField("session_type")
    private Integer sessionType;

    @Schema(description = "家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "教师用户ID")
    @TableField("teacher_user_id")
    private Long teacherUserId;

    @Schema(description = "关联学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "最后一条消息")
    @TableField("last_message")
    private String lastMessage;

    @Schema(description = "最后消息时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("last_message_time")
    private LocalDateTime lastMessageTime;

    @Schema(description = "家长未读数")
    @TableField("parent_unread")
    private Integer parentUnread;

    @Schema(description = "教师未读数")
    @TableField("teacher_unread")
    private Integer teacherUnread;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}