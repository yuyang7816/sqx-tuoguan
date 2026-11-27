package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 学生家长绑定，对应数据表 `student_parent_relation`。
 */
@Getter
@Setter
@TableName("student_parent_relation")
@Schema(name = "StudentParentRelation", description = "学生家长绑定")
public class StudentParentRelation implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "关系")
    @TableField("relation")
    private String relation;

    @Schema(description = "是否主监护人")
    @TableField("is_primary")
    private Integer isPrimary;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}