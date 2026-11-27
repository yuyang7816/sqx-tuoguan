package com.sqx.app.hosting.auth.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 绑定微信小程序 openId。
 */
@Data
public class HostingBindWechatBo {

    @NotBlank
    @Schema(description = "uni.login 返回的 code")
    private String code;
}
