package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 作业管理信息（不含学生提交详情）。
 */
@Data
public class HomeworkMetaVo {
    @Schema(description = "作业ID")
    private Long id;
    @Schema(description = "班级ID")
    private Long classId;
    @Schema(description = "科目")
    private String subject;
    @Schema(description = "标题")
    private String title;
    @Schema(description = "说明")
    private String description;
    @Schema(description = "附件")
    private String attachmentUrls;
    @Schema(description = "截止时间")
    private LocalDateTime deadline;
    @Schema(description = "状态")
    private Integer status;
    @Schema(description = "是否允许迟交")
    private Integer allowLateSubmit;
    @Schema(description = "指定学生ID列表，空表示全班")
    private List<Long> studentIds;
}
