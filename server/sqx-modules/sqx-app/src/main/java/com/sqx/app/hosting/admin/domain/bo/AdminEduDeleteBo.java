package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 管理端教育模块删除
 */
@Getter
@Setter
@Schema(name = "AdminEduDeleteBo", description = "管理端教育模块删除")
public class AdminEduDeleteBo {

    @Schema(description = "模块标识")
    private String module;

    @Schema(description = "主键ID")
    private Long id;
}
