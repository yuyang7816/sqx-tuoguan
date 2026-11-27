package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 前端地图 SDK 配置（Key 请在系统配置中维护）。
 */
@Data
public class MapConfigVo {
    @Schema(description = "地图厂商：tencent / amap")
    private String provider;

    @Schema(description = "腾讯地图 JS API Key（管理端选点）")
    private String tencentJsKey;

    @Schema(description = "高德 JS API Key（家长端导航等）")
    private String amapJsKey;

    @Schema(description = "高德安全密钥（可选）")
    private String amapSecurityCode;
}
