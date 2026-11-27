package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;



/**
 * 请求ID
 */
@Data
public class PickupVo {
    @Schema(description = "请求ID") private Long id;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "接送人姓名") private String guardianName;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "请求时间") private LocalDateTime requestTime;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "超时分钟") private Integer overtimeMinutes;
    @Schema(description = "备注") private String remark;
}
