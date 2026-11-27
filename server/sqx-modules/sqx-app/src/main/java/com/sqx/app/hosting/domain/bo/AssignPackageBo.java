package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 教师为学员指定托管套餐。
 */
@Data
public class AssignPackageBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @NotNull(message = "套餐ID不能为空")
    @Schema(description = "套餐ID")
    private Long packageId;
}
