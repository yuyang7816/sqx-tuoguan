package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;



/**
 * 消息ID
 */
@Data
public class HostingMessageVo {
    @Schema(description = "消息ID") private Long id;
    @Schema(description = "关联学员ID") private Long studentId;
    @Schema(description = "学员姓名") private String studentName;
    @Schema(description = "消息类型") private String msgType;
    @Schema(description = "标题") private String title;
    @Schema(description = "内容") private String content;
    @Schema(description = "业务类型") private String bizType;
    @Schema(description = "业务ID") private Long bizId;
    @Schema(description = "跳转路径") private String jumpUrl;
    @Schema(description = "是否已读") private Integer isRead;
    @Schema(description = "创建时间") private LocalDateTime createTime;
}
