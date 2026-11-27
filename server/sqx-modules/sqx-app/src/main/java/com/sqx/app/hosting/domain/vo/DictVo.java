package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * 字典码
 */
@Data
public class DictVo {
    @Schema(description = "字典码") private String code;
    @Schema(description = "字典值") private String value;
    @Schema(description = "排序") private Integer orderNum;
}
