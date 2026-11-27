package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 教师批改错题订正。
 */
@Data
public class WrongQuestionCorrectReviewBo {
    @NotNull
    @Schema(description = "错题ID")
    private Long wrongQuestionId;

    @NotNull
    @Schema(description = "学生ID")
    private Long studentId;

    @NotNull
    @Schema(description = "是否通过")
    private Boolean pass;

    @Schema(description = "评语")
    private String comment;
}
