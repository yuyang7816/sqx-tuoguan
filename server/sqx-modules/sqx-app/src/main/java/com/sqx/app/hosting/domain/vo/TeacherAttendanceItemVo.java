package com.sqx.app.hosting.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 教师端学员考勤项。
 */
@Data
public class TeacherAttendanceItemVo {
    @Schema(description = "学员ID") private Long studentId;
    @Schema(description = "学员姓名") private String studentName;
    @Schema(description = "学籍号") private String studentNo;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "学员状态文案") private String studentStatusText;
    @Schema(description = "签到时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime checkInTime;
    @Schema(description = "离校时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime checkOutTime;
    @Schema(description = "超时分钟")
    private Integer overtimeMinutes;
    @Schema(description = "请假类型 1事假 2病假 3其他") private Integer leaveType;
    @Schema(description = "请假单ID") private Long leaveId;
    @Schema(description = "考勤记录ID") private Long attendanceId;
    @Schema(description = "累计考勤天数") private Integer totalAttendanceDays;
}
