package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 运营管理员校区权限，对应数据表 `hosting_admin_campus`。
 */
@Getter
@Setter
@TableName("hosting_admin_campus")
@Schema(name = "HostingAdminCampus", description = "运营管理员校区权限")
public class HostingAdminCampus implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "系统管理员用户ID")
    @TableField("sys_user_id")
    private Long sysUserId;

    @Schema(description = "可管理校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;
}
