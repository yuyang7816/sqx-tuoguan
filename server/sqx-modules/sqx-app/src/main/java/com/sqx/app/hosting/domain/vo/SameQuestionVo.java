package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 同款考题项。
 */
@Data
public class SameQuestionVo {

    @Schema(description = "错题ID")
    private Long id;

    @Schema(description = "题目标题")
    private String title;

    @Schema(description = "科目")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "知识点")
    private String knowledgePoint;

    @Schema(description = "题型")
    private String questionType;

    @Schema(description = "正确答案")
    private String correctAnswer;

    @Schema(description = "解析")
    private String analysis;

    @Schema(description = "题目图片")
    private String imageUrls;
}
