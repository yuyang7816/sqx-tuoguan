package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;

/**
 * 考勤月历日标记。
 */
@Data
public class AttendanceCalendarDayVo {
    @Schema(description = "日期") private LocalDate date;
    @Schema(description = "考勤状态码") private Integer status;
    @Schema(description = "状态文案") private String statusText;
    @Schema(description = "是否有事件") private Boolean hasEvent;
}
