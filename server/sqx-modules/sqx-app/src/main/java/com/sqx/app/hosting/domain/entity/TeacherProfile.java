package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 教师资料，对应数据表 `teacher_profile`。
 */
@Getter
@Setter
@TableName("teacher_profile")
@Schema(name = "TeacherProfile", description = "教师资料")
public class TeacherProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "当前校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "当前选中班级ID")
    @TableField("current_class_id")
    private Long currentClassId;

    @Schema(description = "姓名")
    @TableField("name")
    private String name;

    @Schema(description = "工号")
    @TableField("job_no")
    private String jobNo;

    @Schema(description = "职称")
    @TableField("title")
    private String title;

    @Schema(description = "头像")
    @TableField("avatar")
    private String avatar;

    @Schema(description = "手机号")
    @TableField("phone")
    private String phone;

    @Schema(description = "在线状态 1在线 0离线")
    @TableField("online_status")
    private Integer onlineStatus;

    @Schema(description = "消息推送开关 1开0关")
    @TableField("push_enabled")
    private Integer pushEnabled;

    @Schema(description = "免打扰 1开0关")
    @TableField("silent_mode")
    private Integer silentMode;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}