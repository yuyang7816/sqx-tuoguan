package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 托管意见反馈/投诉。
 */
@Getter
@Setter
@TableName("hosting_feedback")
@Schema(name = "HostingFeedback", description = "托管意见反馈/投诉")
public class HostingFeedback implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("user_name")
    private String userName;

    @TableField("role_type")
    private Integer roleType;

    /** 1反馈 2投诉 */
    @TableField("category")
    private Integer category;

    @TableField("type")
    private String type;

    @TableField("content")
    private String content;

    @TableField("contact")
    private String contact;

    @TableField("image")
    private String image;

    @TableField("target_user_id")
    private Long targetUserId;

    @TableField("target_user_name")
    private String targetUserName;

    /** 0待处理 1不处理 2已封号 3已删除 4已处理 */
    @TableField("status")
    private Integer status;

    @TableField("audit_remark")
    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
