package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;



/**
 * 托管用户AI问答记录，对应数据表 `hosting_user_chat_record`。
 */
@Getter
@Setter
@TableName("hosting_user_chat_record")
@Schema(name = "HostingUserChatRecord", description = "托管用户AI问答记录")
public class HostingUserChatRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "提问")
    @TableField("prompt")
    private String prompt;

    @Schema(description = "回答")
    @TableField("answer")
    private String answer;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
