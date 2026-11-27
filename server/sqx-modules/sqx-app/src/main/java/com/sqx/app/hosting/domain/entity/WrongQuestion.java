package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 错题，对应数据表 `wrong_question`。
 */
@Getter
@Setter
@TableName("wrong_question")
@Schema(name = "WrongQuestion", description = "错题")
public class WrongQuestion implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "录入教师用户ID")
    @TableField("teacher_user_id")
    private Long teacherUserId;

    @Schema(description = "题目内容")
    @TableField("title")
    private String title;

    @Schema(description = "科目")
    @TableField("subject")
    private String subject;

    @Schema(description = "年级")
    @TableField("grade")
    private String grade;

    @Schema(description = "题型")
    @TableField("question_type")
    private String questionType;

    @Schema(description = "知识点")
    @TableField("knowledge_point")
    private String knowledgePoint;

    @Schema(description = "错误原因")
    @TableField("wrong_reason")
    private String wrongReason;

    @Schema(description = "正确答案")
    @TableField("correct_answer")
    private String correctAnswer;

    @Schema(description = "解析")
    @TableField("analysis")
    private String analysis;

    @Schema(description = "来源")
    @TableField("source")
    private String source;

    @Schema(description = "扩展字段 JSON")
    @TableField("ext_fields")
    private String extFields;

    @Schema(description = "错题图片")
    @TableField("image_urls")
    private String imageUrls;

    @Schema(description = "状态 1正常 2已归档")
    @TableField("status")
    private Integer status;

    @Schema(description = "录入来源 manual/ocr")
    @TableField("ocr_source")
    private String ocrSource;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}