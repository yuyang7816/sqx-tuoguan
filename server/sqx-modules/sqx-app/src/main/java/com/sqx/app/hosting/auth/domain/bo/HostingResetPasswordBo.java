package com.sqx.app.hosting.auth.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 托管端重置密码请求。
 */
@Data
public class HostingResetPasswordBo {

    @NotBlank(message = "手机号不能为空")
    @Schema(description = "手机号")
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Schema(description = "短信验证码")
    private String verifyCode;

    @Schema(description = "新密码（前端两次输入之一，兼容字段）")
    private String password;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, message = "新密码长度不能少于6位")
    @Schema(description = "新密码（以后端此字段为准）")
    private String newPassword;

    @NotNull(message = "角色类型不能为空")
    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;
}
