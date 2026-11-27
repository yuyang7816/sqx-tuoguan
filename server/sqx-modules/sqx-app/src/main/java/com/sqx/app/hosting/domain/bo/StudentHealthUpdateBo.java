package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 学员健康档案更新请求。
 */
@Data
public class StudentHealthUpdateBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "过敏史")
    private String allergyHistory;

    @Schema(description = "特殊禁忌/健康备注")
    private String healthNote;
}
