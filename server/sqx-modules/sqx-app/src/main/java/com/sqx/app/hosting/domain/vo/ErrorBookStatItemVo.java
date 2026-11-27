package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class ErrorBookStatItemVo {
    @Schema(description = "名称") private String name;
    @Schema(description = "数量") private Integer count;
}
