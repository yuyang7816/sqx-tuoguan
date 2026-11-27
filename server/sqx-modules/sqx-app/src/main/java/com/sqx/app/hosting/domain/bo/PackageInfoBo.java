package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 套餐详情查询。
 */
@Data
public class PackageInfoBo {

    @NotNull(message = "套餐ID不能为空")
    @Schema(description = "套餐ID")
    private Long packageId;
}
