package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;


/**
 * 考勤记录，对应数据表 `attendance_record`。
 */
@Getter
@Setter
@TableName("attendance_record")
@Schema(name = "AttendanceRecord", description = "考勤记录")
public class AttendanceRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "考勤日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @TableField("attendance_date")
    private LocalDate attendanceDate;

    @Schema(description = "考勤状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "入校时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("check_in_time")
    private LocalDateTime checkInTime;

    @Schema(description = "离校时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("check_out_time")
    private LocalDateTime checkOutTime;

    @Schema(description = "超时分钟数")
    @TableField("overtime_minutes")
    private Integer overtimeMinutes;

    @Schema(description = "体温")
    @TableField("temperature")
    private BigDecimal temperature;

    @Schema(description = "健康备注")
    @TableField("health_note")
    private String healthNote;

    @Schema(description = "确认教师用户ID")
    @TableField("confirm_teacher_id")
    private Long confirmTeacherId;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "关联请假ID")
    @TableField("leave_request_id")
    private Long leaveRequestId;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}