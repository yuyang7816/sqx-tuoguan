package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 教师登记临时接送。
 */
@Data
public class TeacherTempPickupBo {
    @NotNull(message = "学生ID不能为空")
    @Schema(description = "学生ID")
    private Long studentId;

    @NotBlank(message = "接送人姓名不能为空")
    @Schema(description = "接送人姓名")
    private String guardianName;

    @Schema(description = "接送人手机号")
    private String guardianPhone;

    @Schema(description = "与学员关系")
    private String guardianRelation;

    @Schema(description = "备注")
    private String remark;
}
