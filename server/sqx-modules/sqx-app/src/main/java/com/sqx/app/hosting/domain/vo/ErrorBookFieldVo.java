package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 错题本动态字段配置。
 */
@Data
public class ErrorBookFieldVo {
    @Schema(description = "字段标识，如 subject、difficulty")
    private String fieldKey;

    @Schema(description = "页面展示名称")
    private String label;

    @Schema(description = "选项字典 type")
    private String dictType;

    @Schema(description = "排序")
    private Integer orderNum;

    @Schema(description = "下拉选项")
    private List<DictVo> options = new ArrayList<>();
}
