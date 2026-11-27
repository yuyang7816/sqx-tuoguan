package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;



/**
 * 消息ID
 */
@Data
public class ChatMessageVo {
    @Schema(description = "消息ID") private Long id;
    @Schema(description = "发送者用户ID") private Long senderUserId;
    @Schema(description = "发送者角色") private Integer senderRole;
    @Schema(description = "消息类型") private Integer msgType;
    @Schema(description = "内容") private String content;
    @Schema(description = "文件URL") private String fileUrl;
    @Schema(description = "是否已读") private Integer isRead;
    @Schema(description = "发送时间") private LocalDateTime createTime;
}
