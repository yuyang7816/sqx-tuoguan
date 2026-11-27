package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;



/**
 * 学生ID
 */
@Data
public class AttendanceDetailBo {
    @NotNull @Schema(description = "学生ID") private Long studentId;
    @NotNull @Schema(description = "考勤日期") private LocalDate attendanceDate;
}
