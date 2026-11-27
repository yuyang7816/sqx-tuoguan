package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 家长端考勤汇总。
 */
@Data
public class ParentAttendanceSummaryVo {
    @Schema(description = "学员ID") private Long studentId;
    @Schema(description = "学员姓名") private String studentName;
    @Schema(description = "查询月份 yyyy-MM") private String month;
    @Schema(description = "本月累计出勤天数") private Integer monthAttendanceDays;
    @Schema(description = "累计考勤天数") private Integer totalAttendanceDays;
    @Schema(description = "今日学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "今日学员状态文案") private String studentStatusText;
    @Schema(description = "月历标记") private List<AttendanceCalendarDayVo> calendarDays;
    @Schema(description = "今日明细") private List<AttendanceDailyEventVo> todayEvents;
}
