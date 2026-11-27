package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端年级保存/更新。
 */
@Getter
@Setter
@Schema(name = "AdminGradeSaveBo", description = "管理端年级保存")
public class AdminGradeSaveBo {
    @Schema(description = "年级ID")
    private Long id;

    @Schema(description = "机构ID")
    private Long institutionId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "年级名称")
    private String name;

    @Schema(description = "排序号")
    private Integer sortNo;

    @Schema(description = "状态 1正常 2停用")
    private Integer status;
}
