package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 聊天消息，对应数据表 `message_record`。
 */
@Getter
@Setter
@TableName("message_record")
@Schema(name = "MessageRecord", description = "聊天消息")
public class MessageRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "会话ID")
    @TableField("session_id")
    private Long sessionId;

    @Schema(description = "发送者用户ID")
    @TableField("sender_user_id")
    private Long senderUserId;

    @Schema(description = "发送者角色")
    @TableField("sender_role")
    private Integer senderRole;

    @Schema(description = "消息类型")
    @TableField("msg_type")
    private Integer msgType;

    @Schema(description = "消息内容")
    @TableField("content")
    private String content;

    @Schema(description = "文件URL")
    @TableField("file_url")
    private String fileUrl;

    @Schema(description = "是否已读")
    @TableField("is_read")
    private Integer isRead;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}