package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学员每日事件。
 */
@Data
public class AttendanceDailyEventVo {
    @Schema(description = "主键") private Long id;
    @Schema(description = "学员ID") private Long studentId;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "事件日期") private LocalDate eventDate;
    @Schema(description = "事件时间") private LocalDateTime eventTime;
    @Schema(description = "事件类型") private String eventType;
    @Schema(description = "标题") private String title;
    @Schema(description = "内容") private String content;
    @Schema(description = "业务类型") private String bizType;
    @Schema(description = "业务ID") private Long bizId;
}
