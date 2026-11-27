package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教师端作业提交列表项
 */
@Data
public class HomeworkSubmissionVo {
    @Schema(description = "提交ID")
    private Long submissionId;

    @Schema(description = "作业ID")
    private Long homeworkId;

    @Schema(description = "学生ID")
    private Long studentId;

    @Schema(description = "学生姓名")
    private String studentName;

    @Schema(description = "学生头像")
    private String studentAvatar;

    @Schema(description = "提交时间")
    private LocalDateTime submitTime;

    @Schema(description = "提交状态")
    private Integer submitStatus;

    @Schema(description = "提交状态文案")
    private String submitStatusText;

    @Schema(description = "提交版本号")
    private Integer version;

    @Schema(description = "星级评分")
    private Integer starScore;

    @Schema(description = "预览图")
    private String previewImageUrl;
}
