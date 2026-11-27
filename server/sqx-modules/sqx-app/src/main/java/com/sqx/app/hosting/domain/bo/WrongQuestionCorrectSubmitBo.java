package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 家长提交错题订正。
 */
@Data
public class WrongQuestionCorrectSubmitBo {
    @NotNull
    @Schema(description = "错题ID")
    private Long wrongQuestionId;

    @NotNull
    @Schema(description = "学生ID")
    private Long studentId;

    @NotBlank
    @Schema(description = "订正图片，逗号分隔")
    private String imageUrls;
}
