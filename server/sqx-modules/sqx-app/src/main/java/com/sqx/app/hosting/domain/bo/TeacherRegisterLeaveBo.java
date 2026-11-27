package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 教师登记请假。
 */
@Data
public class TeacherRegisterLeaveBo {
    @NotNull @Schema(description = "学员ID") private Long studentId;
    @NotNull @Schema(description = "班级ID") private Long classId;
    @NotNull @Schema(description = "请假类型 1事假 2病假 3其他") private Integer leaveType;
    @Schema(description = "请假日期，默认当天") private LocalDate leaveDate;
    @Schema(description = "请假原因") private String reason;
}
