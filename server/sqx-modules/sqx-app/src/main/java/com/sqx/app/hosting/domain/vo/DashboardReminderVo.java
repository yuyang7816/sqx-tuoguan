package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 工作台待办提醒项。
 */
@Data
public class DashboardReminderVo {
    @Schema(description = "标识") private String id;
    @Schema(description = "标题") private String title;
    @Schema(description = "描述") private String desc;
    @Schema(description = "操作文案") private String action;
    @Schema(description = "主题色") private String accent;
    @Schema(description = "图标") private String icon;
    @Schema(description = "跳转路径") private String page;
}
