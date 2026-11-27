package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * 教师端考勤详情保存/补签请求。
 */
@Data
public class AttendanceSaveBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "班级ID")
    private Long classId;

    @NotNull(message = "考勤日期不能为空")
    @Schema(description = "考勤日期")
    private LocalDate attendanceDate;

    @Schema(description = "学员状态码，见 StudentStatus")
    private Integer studentStatus;

    @Schema(description = "体温")
    private String temperature;

    @Schema(description = "健康备注")
    private String healthNote;

    @Schema(description = "备注")
    private String remark;
}
