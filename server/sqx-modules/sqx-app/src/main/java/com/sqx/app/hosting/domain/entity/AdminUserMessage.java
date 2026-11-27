package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;



/**
 * 管理端用户消息，对应数据表 `admin_user_message`。
 */
@Getter
@Setter
@TableName("admin_user_message")
@Schema(name = "AdminUserMessage", description = "管理端用户消息")
public class AdminUserMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "用户名称")
    @TableField("user_name")
    private String userName;

    @Schema(description = "标题")
    @TableField("title")
    private String title;

    @Schema(description = "内容")
    @TableField("content")
    private String content;

    @Schema(description = "图片")
    @TableField("image")
    private String image;

    @Schema(description = "类型 2反馈 3投诉 4注销 5用户消息")
    @TableField("state")
    private Integer state;

    @Schema(description = "平台")
    @TableField("platform")
    private String platform;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "审核状态")
    @TableField("audit_status")
    private Integer auditStatus;

    @Schema(description = "审核备注")
    @TableField("audit_remark")
    private String auditRemark;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
