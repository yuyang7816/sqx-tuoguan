package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotBlank;



/**
 * 字典类型
 */
@Data
public class DictQueryBo {
    @NotBlank @Schema(description = "字典类型") private String type;
}
