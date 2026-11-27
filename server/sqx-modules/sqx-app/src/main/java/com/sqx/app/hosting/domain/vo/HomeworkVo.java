package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;



/**
 * 作业ID
 */
@Data
public class HomeworkVo {
    @Schema(description = "作业ID") private Long id;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "科目") private String subject;
    @Schema(description = "标题") private String title;
    @Schema(description = "说明") private String description;
    @Schema(description = "附件") private String attachmentUrls;
    @Schema(description = "截止时间") private LocalDateTime deadline;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "状态文案") private String statusText;
    @Schema(description = "提交状态") private Integer submissionStatus;
    @Schema(description = "提交状态文案") private String submitStatusText;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "教师用户ID") private Long teacherUserId;
    @Schema(description = "教师姓名") private String teacherName;
    @Schema(description = "班级总人数") private Integer totalCount;
    @Schema(description = "已提交人数") private Integer submitCount;
    @Schema(description = "未提交人数") private Integer unsubmittedCount;
    @Schema(description = "待批改人数") private Integer pendingReviewCount;
}
