package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 托管端消息推送设置。
 */
@Data
public class HostingSettingsVo {
    @Schema(description = "新消息推送提醒 1开0关")
    private Integer pushEnabled;

    @Schema(description = "免打扰模式 1开0关")
    private Integer silentMode;
}
