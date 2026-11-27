package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 校区保存/更新请求。
 */
@Data
public class AdminCampusSaveBo {

    @Schema(description = "校区ID，更新时必填")
    private Long id;

    @NotNull(message = "机构ID不能为空")
    @Schema(description = "机构ID")
    private Long institutionId;

    @NotBlank(message = "校区名称不能为空")
    @Schema(description = "校区名称")
    private String name;

    @Schema(description = "校区地址")
    private String address;

    @Schema(description = "状态 1启用 0停用")
    private Integer status;
}
