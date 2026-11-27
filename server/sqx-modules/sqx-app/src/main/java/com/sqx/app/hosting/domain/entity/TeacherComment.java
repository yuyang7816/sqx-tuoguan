package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 教师评论，对应数据表 `teacher_comment`。
 */
@Getter
@Setter
@TableName("teacher_comment")
@Schema(name = "TeacherComment", description = "教师评论")
public class TeacherComment implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "教师资料ID")
    @TableField("teacher_id")
    private Long teacherId;

    @Schema(description = "教师姓名")
    @TableField("teacher_name")
    private String teacherName;

    @Schema(description = "评论用户")
    @TableField("comment_user")
    private String commentUser;

    @Schema(description = "用户头像")
    @TableField("user_avatar")
    private String userAvatar;

    @Schema(description = "评论内容")
    @TableField("content")
    private String content;

    @Schema(description = "评分")
    @TableField("rating")
    private Integer rating;

    @Schema(description = "评论时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("comment_time")
    private LocalDateTime commentTime;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;
}
