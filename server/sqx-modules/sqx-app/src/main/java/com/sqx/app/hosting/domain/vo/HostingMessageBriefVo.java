package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息简要信息（首页最新通知）。
 */
@Data
public class HostingMessageBriefVo {
    @Schema(description = "消息ID") private Long id;
    @Schema(description = "学员ID") private Long studentId;
    @Schema(description = "学员姓名") private String studentName;
    @Schema(description = "消息类型") private String msgType;
    @Schema(description = "标题") private String title;
    @Schema(description = "内容") private String content;
    @Schema(description = "是否已读 0否 1是") private Integer isRead;
    @Schema(description = "创建时间") private LocalDateTime createTime;
}
