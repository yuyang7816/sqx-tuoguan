package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;



/**
 * 作业ID
 */
@Data
public class HomeworkDetailVo {
    @Schema(description = "作业ID") private Long id;
    @Schema(description = "科目") private String subject;
    @Schema(description = "标题") private String title;
    @Schema(description = "说明") private String description;
    @Schema(description = "附件") private String attachmentUrls;
    @Schema(description = "示例音频URL") private String sampleAudioUrl;
    @Schema(description = "截止时间") private LocalDateTime deadline;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "提交ID") private Long submissionId;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "学生头像") private String studentAvatar;
    @Schema(description = "提交状态") private Integer submitStatus;
    @Schema(description = "提交状态文案") private String submitStatusText;
    @Schema(description = "提交版本号") private Integer version;
    @Schema(description = "提交内容") private String submitContent;
    @Schema(description = "提交时间") private LocalDateTime submitTime;
    @Schema(description = "提交附件") private List<HomeworkFileVo> submitFiles;
    @Schema(description = "星级评分") private Integer starScore;
    @Schema(description = "老师点评") private String reviewComment;
    @Schema(description = "错题图片") private String wrongImageUrls;
    @Schema(description = "语音点评") private String voiceUrl;
    @Schema(description = "布置教师用户ID") private Long teacherUserId;
    @Schema(description = "布置教师姓名") private String teacherName;
}
