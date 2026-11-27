package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;
import java.time.YearMonth;



/**
 * 学生ID
 */
@Data
public class AttendanceMonthBo {
    @NotNull @Schema(description = "学生ID") private Long studentId;
    @NotNull @Schema(description = "查询月份 yyyy-MM") private YearMonth month;
}
