package com.sqx.app.hosting.chat.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 家校聊天 WebSocket 推送消息体。
 */
@Data
public class HostingChatWsMessageVo {

    @Schema(description = "WebSocket业务类型")
    private String bizType;

    @Schema(description = "会话ID")
    private Long sessionId;

    @Schema(description = "消息ID")
    private Long id;

    @Schema(description = "发送方角色 1家长 2教师")
    private Integer senderRole;

    @Schema(description = "消息类型 1文本 2图片 3文件")
    private Integer msgType;

    @Schema(description = "消息内容")
    private String content;

    @Schema(description = "文件地址")
    private String fileUrl;

    @Schema(description = "学生ID")
    private Long studentId;

    @Schema(description = "发送时间")
    private LocalDateTime createTime;
}
