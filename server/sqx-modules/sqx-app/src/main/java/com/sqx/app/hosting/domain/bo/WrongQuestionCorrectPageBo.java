package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师端待核销错题分页。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class WrongQuestionCorrectPageBo extends PageParam {
    @Schema(description = "学生ID")
    private Long studentId;

    @Schema(description = "关键词")
    private String keyword;

    @Schema(description = "订正状态，默认已提交")
    private Integer correctStatus;
}
