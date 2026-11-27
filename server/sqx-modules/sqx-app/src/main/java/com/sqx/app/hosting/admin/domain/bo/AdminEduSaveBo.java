package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;



/**
 * 管理端教育模块保存
 */
@Getter
@Setter
@Schema(name = "AdminEduSaveBo", description = "管理端教育模块保存")
public class AdminEduSaveBo {

    @Schema(description = "模块标识")
    private String module;

    @Schema(description = "业务数据")
    private Map<String, Object> data;
}
