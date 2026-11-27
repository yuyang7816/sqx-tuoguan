package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 年级，对应数据表 `org_grade`。
 */
@Getter
@Setter
@TableName("org_grade")
@Schema(name = "OrgGrade", description = "年级")
public class OrgGrade implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "年级ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "年级名称")
    @TableField("name")
    private String name;

    @Schema(description = "排序号")
    @TableField("sort_no")
    private Integer sortNo;

    @Schema(description = "状态 1正常 2停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}
