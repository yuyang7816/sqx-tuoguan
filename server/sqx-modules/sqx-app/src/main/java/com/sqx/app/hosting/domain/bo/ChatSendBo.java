package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 会话ID，新建时可空
 */
@Data
public class ChatSendBo {
    @Schema(description = "会话ID，新建时可空") private Long sessionId;
    @Schema(description = "教师用户ID") private Long teacherUserId;
    @Schema(description = "家长用户ID") private Long parentUserId;
    @Schema(description = "学生ID") private Long studentId;
    @NotNull @Schema(description = "消息类型 1文本2图片3文件4语音") private Integer msgType;
    @Schema(description = "消息内容") private String content;
    @Schema(description = "文件URL") private String fileUrl;
}
