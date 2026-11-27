package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 接送人保存请求（新增/修改）。
 */
@Data
public class GuardianSaveBo {

    @Schema(description = "接送人ID，修改时必填")
    private Long guardianId;

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "关系")
    private String relation;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "头像")
    private String avatar;
}
