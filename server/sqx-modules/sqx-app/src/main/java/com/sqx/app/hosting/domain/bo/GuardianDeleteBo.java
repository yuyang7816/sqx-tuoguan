package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 接送人删除请求。
 */
@Data
public class GuardianDeleteBo {

    @NotNull(message = "接送人ID不能为空")
    @Schema(description = "接送人ID")
    private Long guardianId;

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;
}
