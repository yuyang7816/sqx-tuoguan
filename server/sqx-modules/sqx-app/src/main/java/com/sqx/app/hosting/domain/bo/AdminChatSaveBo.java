package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 管理端聊天记录新增参数。
 */
@Data
public class AdminChatSaveBo {

    @NotNull
    @Schema(description = "用户ID")
    private Long userId;

    @NotBlank
    @Schema(description = "提问内容")
    private String prompt;

    @Schema(description = "回答内容")
    private String answer;
}
