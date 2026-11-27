package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;



/**
 * 管理端详情查询
 */
@Getter
@Setter
@Schema(name = "AdminInfoBo", description = "管理端详情查询")
public class AdminInfoBo {

    @NotNull(message = "id不能为空")
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "模块标识")
    private String module;
}
