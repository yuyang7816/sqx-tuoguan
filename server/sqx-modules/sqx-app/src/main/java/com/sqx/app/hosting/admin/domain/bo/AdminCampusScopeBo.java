package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 运营管理员校区权限配置请求。
 */
@Data
public class AdminCampusScopeBo {

    @NotNull(message = "管理员用户ID不能为空")
    @Schema(description = "系统管理员用户ID")
    private Long sysUserId;

    @Schema(description = "可管理校区ID列表")
    private List<Long> campusIds;
}
