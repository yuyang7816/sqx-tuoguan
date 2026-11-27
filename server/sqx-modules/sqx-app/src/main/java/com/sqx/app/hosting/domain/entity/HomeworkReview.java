package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 作业批改，对应数据表 `homework_review`。
 */
@Getter
@Setter
@TableName("homework_review")
@Schema(name = "HomeworkReview", description = "作业批改")
public class HomeworkReview implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "提交ID")
    @TableField("submission_id")
    private Long submissionId;

    @Schema(description = "批改教师用户ID")
    @TableField("teacher_user_id")
    private Long teacherUserId;

    @Schema(description = "星级评分")
    @TableField("star_score")
    private Integer starScore;

    @Schema(description = "文字点评")
    @TableField("comment")
    private String comment;

    @Schema(description = "错题图片")
    @TableField("wrong_image_urls")
    private String wrongImageUrls;

    @Schema(description = "语音点评URL")
    @TableField("voice_url")
    private String voiceUrl;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}