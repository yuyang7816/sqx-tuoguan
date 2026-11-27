package com.sqx.app.hosting.auth.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 托管端验证码登录请求。
 */
@Data
public class HostingPhoneCodeLoginBo {

    @NotBlank(message = "手机号不能为空")
    @Schema(description = "手机号")
    private String phoneNo;

    @NotBlank(message = "验证码不能为空")
    @Schema(description = "验证码")
    private String verifyCode;

    @NotNull(message = "角色类型不能为空")
    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;
}
