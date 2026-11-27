package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 班级，对应数据表 `org_class`。
 */
@Getter
@Setter
@TableName("org_class")
@Schema(name = "OrgClass", description = "班级")
public class OrgClass implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "班级ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "年级ID")
    @TableField("grade_id")
    private Long gradeId;

    @Schema(description = "班级名称")
    @TableField("name")
    private String name;

    @Schema(description = "年级")
    @TableField("grade")
    private String grade;

    @Schema(description = "状态 1启用 2停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "学生人数")
    @TableField("student_count")
    private Integer studentCount;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}