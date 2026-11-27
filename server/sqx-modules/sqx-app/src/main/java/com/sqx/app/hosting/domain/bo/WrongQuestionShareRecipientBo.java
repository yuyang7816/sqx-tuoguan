package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 练习卷精确接收人（学员 + 家长）。
 */
@Data
public class WrongQuestionShareRecipientBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @NotNull(message = "家长用户ID不能为空")
    @Schema(description = "家长用户ID")
    private Long parentUserId;
}
