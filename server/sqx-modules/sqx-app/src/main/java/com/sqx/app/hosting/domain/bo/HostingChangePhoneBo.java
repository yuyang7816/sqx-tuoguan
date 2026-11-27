package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 更换绑定手机号。
 */
@Data
public class HostingChangePhoneBo {
    @NotNull @Schema(description = "角色类型 1家长 2教师") private Integer roleType;
    @NotBlank @Schema(description = "新手机号") private String phone;
    @NotBlank @Schema(description = "短信验证码") private String verifyCode;
}
