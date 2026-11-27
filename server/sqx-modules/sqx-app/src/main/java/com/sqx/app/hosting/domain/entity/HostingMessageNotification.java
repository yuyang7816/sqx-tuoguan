package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 站内消息通知，对应数据表 `hosting_message_notification`。
 */
@Getter
@Setter
@TableName("hosting_message_notification")
@Schema(name = "HostingMessageNotification", description = "站内消息通知")
public class HostingMessageNotification implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "接收用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "关联学员ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "接收角色")
    @TableField("role_type")
    private Integer roleType;

    @Schema(description = "消息类型")
    @TableField("msg_type")
    private String msgType;

    @Schema(description = "标题")
    @TableField("title")
    private String title;

    @Schema(description = "内容")
    @TableField("content")
    private String content;

    @Schema(description = "业务类型")
    @TableField("biz_type")
    private String bizType;

    @Schema(description = "业务ID")
    @TableField("biz_id")
    private Long bizId;

    @Schema(description = "跳转路径")
    @TableField("jump_url")
    private String jumpUrl;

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