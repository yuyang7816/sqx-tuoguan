package com.sqx.app.hosting.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;



/**
 * 记录ID
 */
@Data
public class AttendanceVo {
    @Schema(description = "记录ID") private Long id;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "考勤日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate attendanceDate;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "入校时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime checkInTime;
    @Schema(description = "离校时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime checkOutTime;
    @Schema(description = "体温") private BigDecimal temperature;
    @Schema(description = "健康备注") private String healthNote;
    @Schema(description = "确认教师") private String confirmTeacherName;
    @Schema(description = "备注") private String remark;
    @Schema(description = "超时分钟") private Integer overtimeMinutes;
    @Schema(description = "学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "学员状态文案") private String studentStatusText;
    @Schema(description = "历史考勤记录") private List<AttendanceHistoryVo> historyRecords;
}
