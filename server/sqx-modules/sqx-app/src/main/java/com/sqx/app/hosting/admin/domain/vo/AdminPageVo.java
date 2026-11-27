package com.sqx.app.hosting.admin.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;



/**
 * 管理端分页结果
 */
@Getter
@Setter
@Schema(name = "AdminPageVo", description = "管理端分页结果")
public class AdminPageVo {

    @Schema(description = "数据列表")
    private List<Map<String, Object>> list;

    @Schema(description = "总条数")
    private long total;
}
