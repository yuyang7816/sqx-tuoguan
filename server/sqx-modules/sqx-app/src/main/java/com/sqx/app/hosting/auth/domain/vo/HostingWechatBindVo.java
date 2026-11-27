package com.sqx.app.hosting.auth.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 微信 openId 绑定结果。
 */
@Data
public class HostingWechatBindVo {

    @Schema(description = "微信 openId")
    private String openId;
}
