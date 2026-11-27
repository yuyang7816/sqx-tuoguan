package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 作业，对应数据表 `homework_task`。
 */
@Getter
@Setter
@TableName("homework_task")
@Schema(name = "HomeworkTask", description = "作业")
public class HomeworkTask implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "发布教师用户ID")
    @TableField("teacher_user_id")
    private Long teacherUserId;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "科目")
    @TableField("subject")
    private String subject;

    @Schema(description = "作业标题")
    @TableField("title")
    private String title;

    @Schema(description = "作业说明")
    @TableField("description")
    private String description;

    @Schema(description = "附件URL")
    @TableField("attachment_urls")
    private String attachmentUrls;

    @Schema(description = "截止时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("deadline")
    private LocalDateTime deadline;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "允许补交")
    @TableField("allow_late_submit")
    private Integer allowLateSubmit;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}