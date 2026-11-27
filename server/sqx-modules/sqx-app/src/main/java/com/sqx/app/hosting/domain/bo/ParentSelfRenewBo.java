package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 家长端自助续费下单参数。
 */
@Data
public class ParentSelfRenewBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @NotNull(message = "套餐ID不能为空")
    @Schema(description = "续费套餐ID")
    private Long packageId;
}
