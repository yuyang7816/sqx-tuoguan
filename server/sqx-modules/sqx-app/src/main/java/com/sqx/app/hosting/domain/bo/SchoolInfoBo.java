package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 学校详情查询。
 */
@Data
public class SchoolInfoBo {
    @NotNull(message = "学校ID不能为空")
    @Schema(description = "学校ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long schoolId;
}
