package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 作业提交，对应数据表 `homework_submission`。
 */
@Getter
@Setter
@TableName("homework_submission")
@Schema(name = "HomeworkSubmission", description = "作业提交")
public class HomeworkSubmission implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "作业ID")
    @TableField("homework_id")
    private Long homeworkId;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "提交家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "文本内容")
    @TableField("content")
    private String content;

    @Schema(description = "提交版本号")
    @TableField("version")
    private Integer version;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("submit_time")
    private LocalDateTime submitTime;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}