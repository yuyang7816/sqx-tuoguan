package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 作业下发范围，对应数据表 `homework_assign_scope`。
 */
@Getter
@Setter
@TableName("homework_assign_scope")
@Schema(name = "HomeworkAssignScope", description = "作业下发范围")
public class HomeworkAssignScope implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "作业ID")
    @TableField("homework_id")
    private Long homeworkId;

    @Schema(description = "范围类型")
    @TableField("scope_type")
    private Integer scopeType;

    @Schema(description = "范围ID")
    @TableField("scope_id")
    private Long scopeId;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}