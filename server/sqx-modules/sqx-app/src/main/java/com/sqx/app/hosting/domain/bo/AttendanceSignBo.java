package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;



/**
 * 学生ID
 */
@Data
public class AttendanceSignBo {
    @NotNull @Schema(description = "学生ID") private Long studentId;
    @NotNull @Schema(description = "班级ID") private Long classId;
    @Schema(description = "考勤日期，默认今天") private LocalDate attendanceDate;
    @NotNull @Schema(description = "考勤状态") private Integer status;
    @Schema(description = "体温") private BigDecimal temperature;
    @Schema(description = "健康备注") private String healthNote;
    @Schema(description = "备注") private String remark;
}
