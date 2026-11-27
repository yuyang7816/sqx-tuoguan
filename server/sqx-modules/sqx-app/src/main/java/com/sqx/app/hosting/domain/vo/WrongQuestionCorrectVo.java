package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 错题订正任务（按学生关联维度）。
 */
@Data
public class WrongQuestionCorrectVo {
    @Schema(description = "关联ID")
    private Long relationId;
    @Schema(description = "错题ID")
    private Long wrongQuestionId;
    @Schema(description = "学生ID")
    private Long studentId;
    @Schema(description = "学生姓名")
    private String studentName;
    @Schema(description = "学生头像")
    private String studentAvatar;
    @Schema(description = "题目标题")
    private String title;
    @Schema(description = "科目")
    private String subject;
    @Schema(description = "年级")
    private String grade;
    @Schema(description = "原题图片")
    private String imageUrls;
    @Schema(description = "订正图片")
    private String correctImageUrls;
    @Schema(description = "订正状态")
    private Integer correctStatus;
    @Schema(description = "订正状态文案")
    private String correctStatusText;
    @Schema(description = "重练次数")
    private Integer retryCount;
    @Schema(description = "提交时间")
    private LocalDateTime submitTime;
    @Schema(description = "批改评语")
    private String reviewComment;
    @Schema(description = "批改时间")
    private LocalDateTime reviewTime;
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
