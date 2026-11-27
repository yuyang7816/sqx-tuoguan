package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学员每日事件明细，对应数据表 `attendance_daily_event`。
 */
@Getter
@Setter
@TableName("attendance_daily_event")
@Schema(name = "AttendanceDailyEvent", description = "学员每日事件明细")
public class AttendanceDailyEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "学员ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "事件日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("event_date")
    private LocalDate eventDate;

    @Schema(description = "事件时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("event_time")
    private LocalDateTime eventTime;

    @Schema(description = "事件类型")
    @TableField("event_type")
    private String eventType;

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

    @Schema(description = "操作人用户ID")
    @TableField("operator_user_id")
    private Long operatorUserId;

    @Schema(description = "操作人角色 1家长 2教师")
    @TableField("operator_role")
    private Integer operatorRole;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
