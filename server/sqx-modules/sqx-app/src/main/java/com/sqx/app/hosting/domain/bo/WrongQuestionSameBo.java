package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 同款考题查询参数。
 */
@Data
public class WrongQuestionSameBo {

    @Schema(description = "错题ID")
    private Long wrongQuestionId;

    @Schema(description = "科目")
    private String subject;

    @Schema(description = "知识点")
    private String knowledgePoint;

    @Schema(description = "返回条数，默认10")
    private Integer limit;

    @Schema(description = "跳过 AI，仅查本地相似题（导出场景用，避免重复调用大模型）")
    private Boolean skipAi;
}
