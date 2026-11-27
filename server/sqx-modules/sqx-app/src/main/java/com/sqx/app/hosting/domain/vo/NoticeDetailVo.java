package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知公告详情。
 */
@Data
public class NoticeDetailVo {
    @Schema(description = "通知ID") private Long id;
    @Schema(description = "标题") private String title;
    @Schema(description = "内容") private String content;
    @Schema(description = "发布时间") private LocalDateTime publishTime;
    @Schema(description = "是否已读") private Boolean read;
}
