package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 家长更新孩子档案（当前支持头像）。
 */
@Data
public class ParentStudentUpdateBo {
    @NotNull(message = "学生ID不能为空")
    @Schema(description = "学生ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long studentId;

    @Schema(description = "学员头像URL")
    private String avatar;
}
