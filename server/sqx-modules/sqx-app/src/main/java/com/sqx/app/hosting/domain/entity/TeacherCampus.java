package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 教师校区关系，对应数据表 `teacher_campus`。
 */
@Getter
@Setter
@TableName("teacher_campus")
@Schema(name = "TeacherCampus", description = "教师校区关系")
public class TeacherCampus implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "教师用户ID")
    @TableField("teacher_user_id")
    private Long teacherUserId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;
}
