package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 家长查询接送二维码。
 */
@Data
public class ParentPickupQrBo {

    @NotNull
    @Schema(description = "学生ID")
    private Long studentId;

    @Schema(description = "接送请求ID（可选，有则精确查询）")
    private Long pickupRequestId;
}
