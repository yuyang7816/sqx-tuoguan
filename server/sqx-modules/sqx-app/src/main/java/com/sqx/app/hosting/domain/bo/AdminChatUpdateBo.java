package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 管理端聊天记录修改参数。
 */
@Data
public class AdminChatUpdateBo {

    @NotNull
    @Schema(description = "聊天记录ID")
    private Long chatId;

    @Schema(description = "提问内容")
    private String prompt;

    @Schema(description = "回答内容")
    private String answer;
}
