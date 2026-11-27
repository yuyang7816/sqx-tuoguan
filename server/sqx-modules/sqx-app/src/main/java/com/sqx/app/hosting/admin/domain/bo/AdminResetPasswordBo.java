package com.sqx.app.hosting.admin.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 管理端重置托管账号密码请求（重置为手机号）。
 */
@Data
public class AdminResetPasswordBo {

    @NotBlank(message = "手机号不能为空")
    @Schema(description = "手机号")
    private String phone;
}
