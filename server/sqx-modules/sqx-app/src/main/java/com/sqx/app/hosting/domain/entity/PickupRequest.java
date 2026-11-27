package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 接送请求，对应数据表 `pickup_request`。
 */
@Getter
@Setter
@TableName("pickup_request")
@Schema(name = "PickupRequest", description = "接送请求")
public class PickupRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "接送人ID")
    @TableField("guardian_id")
    private Long guardianId;

    @Schema(description = "接送人姓名")
    @TableField("guardian_name")
    private String guardianName;

    @Schema(description = "发起家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "请求时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("request_time")
    private LocalDateTime requestTime;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "来源 1家长发起 2教师发起")
    @TableField("source_type")
    private Integer sourceType;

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