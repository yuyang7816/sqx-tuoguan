package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 请假申请，对应数据表 `leave_request`。
 */
@Getter
@Setter
@TableName("leave_request")
@Schema(name = "LeaveRequest", description = "请假申请")
public class LeaveRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "申请人用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "请假类型")
    @TableField("leave_type")
    private Integer leaveType;

    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("start_time")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("end_time")
    private LocalDateTime endTime;

    @Schema(description = "请假原因")
    @TableField("reason")
    private String reason;

    @Schema(description = "证明材料")
    @TableField("attachment_urls")
    private String attachmentUrls;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "审批教师用户ID")
    @TableField("approve_teacher_id")
    private Long approveTeacherId;

    @Schema(description = "审批备注")
    @TableField("approve_remark")
    private String approveRemark;

    @Schema(description = "审批时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("approve_time")
    private LocalDateTime approveTime;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}