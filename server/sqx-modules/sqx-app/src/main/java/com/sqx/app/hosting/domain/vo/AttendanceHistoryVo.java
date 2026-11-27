package com.sqx.app.hosting.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学员历史考勤记录（考勤详情页展示）。
 */
@Data
public class AttendanceHistoryVo {
    @Schema(description = "考勤记录ID") private Long recordId;
    @Schema(description = "考勤日期") private LocalDate date;
    @Schema(description = "日期展示，如 04月22日") private String dateLabel;
    @Schema(description = "打卡时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime checkInTime;
    @Schema(description = "时间展示，如 08:12") private String timeLabel;
    @Schema(description = "学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "状态展示文案，如 正常/迟到/缺勤") private String studentStatusText;
    @Schema(description = "请假类型文案，如 事假/病假") private String leaveTypeText;
    @Schema(description = "请假开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime leaveStartTime;
    @Schema(description = "请假结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime leaveEndTime;
}
