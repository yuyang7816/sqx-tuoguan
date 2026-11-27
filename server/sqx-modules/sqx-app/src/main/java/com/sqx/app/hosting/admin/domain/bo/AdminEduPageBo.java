package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 管理端教育模块分页查询
 */
@Getter
@Setter
@Schema(name = "AdminEduPageBo", description = "管理端教育模块分页查询")
public class AdminEduPageBo extends AdminPageBo {

    @Schema(description = "模块标识")
    private String module;

    @Schema(description = "子模块标识")
    private String childModule;

    @Schema(description = "关联字段")
    private String relationField;

    @Schema(description = "关联值")
    private String relationValue;

    @Schema(description = "学校ID")
    private Long schoolId;
}
