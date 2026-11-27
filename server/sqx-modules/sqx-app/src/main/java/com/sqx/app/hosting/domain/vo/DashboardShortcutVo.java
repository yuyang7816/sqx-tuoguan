package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 工作台快捷入口。
 */
@Data
public class DashboardShortcutVo {
    @Schema(description = "标题") private String title;
    @Schema(description = "图标") private String icon;
    @Schema(description = "颜色") private String color;
    @Schema(description = "跳转路径") private String page;
}
