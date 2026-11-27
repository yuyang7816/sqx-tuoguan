package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

@Data
public class WrongQuestionUpdateBo {
    @NotNull
    @Schema(description = "错题ID")
    private Long id;

    @NotBlank
    @Schema(description = "题目内容")
    private String title;

    @Schema(description = "科目") private String subject;
    @Schema(description = "年级") private String grade;
    @Schema(description = "题型") private String questionType;
    @Schema(description = "知识点") private String knowledgePoint;
    @Schema(description = "错误原因") private String wrongReason;
    @Schema(description = "正确答案") private String correctAnswer;
    @Schema(description = "解析") private String analysis;
    @Schema(description = "来源") private String source;
    @Schema(description = "错题图片") private String imageUrls;
    @Schema(description = "录入来源 manual/ocr") private String ocrSource;
    @Schema(description = "关联学生ID") private List<Long> studentIds;
    @Schema(description = "动态字段值，key 为 fieldKey") private Map<String, String> fieldValues;
}
