package com.sqx.app.hosting.auth.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 微信小程序手机号一键登录。
 */
@Data
public class HostingWxPhoneLoginBo {

    @NotBlank
    @Schema(description = "uni.login 返回的 code（换 openId）")
    private String loginCode;

    @NotBlank
    @Schema(description = "button open-type=getPhoneNumber 返回的 code（换手机号）")
    private String phoneCode;

    @NotNull
    @Schema(description = "角色类型：1家长 2教师", example = "1")
    private Integer roleType;
}
