package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalTime;

/**
 * 班级上课时间表，对应数据表 `org_class_schedule`。
 */
@Getter
@Setter
@TableName("org_class_schedule")
@Schema(name = "OrgClassSchedule", description = "班级上课时间表")
public class OrgClassSchedule implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "星期 1-7")
    @TableField("weekday")
    private Integer weekday;

    @Schema(description = "上课开始时间")
    @JsonFormat(pattern = "HH:mm:ss")
    @TableField("class_start_time")
    private LocalTime classStartTime;

    @Schema(description = "下课时间")
    @JsonFormat(pattern = "HH:mm:ss")
    @TableField("class_end_time")
    private LocalTime classEndTime;

    @Schema(description = "接走截止时间")
    @JsonFormat(pattern = "HH:mm:ss")
    @TableField("pickup_deadline_time")
    private LocalTime pickupDeadlineTime;

    @Schema(description = "超时阈值分钟")
    @TableField("overtime_minutes")
    private Integer overtimeMinutes;

    @Schema(description = "状态 1启用 0停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}
