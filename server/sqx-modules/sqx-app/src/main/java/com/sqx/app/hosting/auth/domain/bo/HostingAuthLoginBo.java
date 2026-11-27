package com.sqx.app.hosting.auth.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;



/**
 * 手机号
 */
@Data
public class HostingAuthLoginBo {

    @NotBlank(message = "手机号不能为空")
    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "密码，密码登录时必填")
    private String password;

    @Schema(description = "验证码，验证码登录时必填")
    private String verifyCode;

    @NotNull(message = "角色类型不能为空")
    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;

    @NotBlank(message = "登录方式不能为空")
    @Schema(description = "登录方式 password/code")
    private String loginType;
}
