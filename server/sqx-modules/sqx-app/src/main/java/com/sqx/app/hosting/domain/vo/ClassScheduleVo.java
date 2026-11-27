package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 班级课表项。
 */
@Data
public class ClassScheduleVo {
    @Schema(description = "主键") private Long id;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "星期 1-7") private Integer weekday;
    @Schema(description = "上课开始时间 HH:mm:ss") private String classStartTime;
    @Schema(description = "下课时间 HH:mm:ss") private String classEndTime;
    @Schema(description = "接走截止时间 HH:mm:ss") private String pickupDeadlineTime;
    @Schema(description = "超时阈值分钟") private Integer overtimeMinutes;
    @Schema(description = "状态 1启用 0停用") private Integer status;
}
