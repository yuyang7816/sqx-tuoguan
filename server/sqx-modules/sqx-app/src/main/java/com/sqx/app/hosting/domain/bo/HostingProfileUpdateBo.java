package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 托管端个人信息更新请求。
 */
@Data
public class HostingProfileUpdateBo {

    @NotNull(message = "角色类型不能为空")
    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "头像URL")
    private String avatar;
}
