package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 错题学生关联，对应数据表 `wrong_question_student`。
 */
@Getter
@Setter
@TableName("wrong_question_student")
@Schema(name = "WrongQuestionStudent", description = "错题学生关联")
public class WrongQuestionStudent implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "错题ID")
    @TableField("wrong_question_id")
    private Long wrongQuestionId;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "重练次数")
    @TableField("retry_count")
    private Integer retryCount;

    @Schema(description = "最近重练时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("last_retry_time")
    private java.time.LocalDateTime lastRetryTime;

    @Schema(description = "订正状态 1待订正 2已提交 3已通过 4再订正")
    @TableField("correct_status")
    private Integer correctStatus;

    @Schema(description = "订正图片")
    @TableField("correct_image_urls")
    private String correctImageUrls;

    @Schema(description = "订正提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("submit_time")
    private java.time.LocalDateTime submitTime;

    @Schema(description = "批改评语")
    @TableField("review_comment")
    private String reviewComment;

    @Schema(description = "批改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("review_time")
    private java.time.LocalDateTime reviewTime;

    @Schema(description = "批改教师用户ID")
    @TableField("reviewed_by")
    private Long reviewedBy;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}