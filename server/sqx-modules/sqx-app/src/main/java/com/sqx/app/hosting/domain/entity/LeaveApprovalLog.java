package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 请假审批日志，对应数据表 `leave_approval_log`。
 */
@Getter
@Setter
@TableName("leave_approval_log")
@Schema(name = "LeaveApprovalLog", description = "请假审批日志")
public class LeaveApprovalLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "请假单ID")
    @TableField("leave_id")
    private Long leaveId;

    @Schema(description = "操作人用户ID")
    @TableField("operator_id")
    private Long operatorId;

    @Schema(description = "动作")
    @TableField("action")
    private Integer action;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}