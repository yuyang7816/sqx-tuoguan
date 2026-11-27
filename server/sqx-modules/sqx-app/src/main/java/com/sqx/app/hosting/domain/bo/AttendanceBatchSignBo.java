package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;



/**
 * 班级ID
 */
@Data
public class AttendanceBatchSignBo {
    @NotNull @Schema(description = "班级ID") private Long classId;
    @Schema(description = "考勤日期") private LocalDate attendanceDate;
    @NotNull @Schema(description = "考勤状态") private Integer status;
    @NotEmpty @Schema(description = "学生ID列表") private List<Long> studentIds;
}
