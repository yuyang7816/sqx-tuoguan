package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 接送核验记录，对应数据表 `pickup_verify_record`。
 */
@Getter
@Setter
@TableName("pickup_verify_record")
@Schema(name = "PickupVerifyRecord", description = "接送核验记录")
public class PickupVerifyRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "接送请求ID")
    @TableField("pickup_request_id")
    private Long pickupRequestId;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "接送人ID")
    @TableField("guardian_id")
    private Long guardianId;

    @Schema(description = "接送人姓名")
    @TableField("guardian_name")
    private String guardianName;

    @Schema(description = "核验方式")
    @TableField("verify_method")
    private Integer verifyMethod;

    @Schema(description = "核验教师用户ID")
    @TableField("verify_teacher_id")
    private Long verifyTeacherId;

    @Schema(description = "存档照片")
    @TableField("photo_url")
    private String photoUrl;

    @Schema(description = "存档照片JSON数组")
    @TableField("photo_urls")
    private String photoUrls;

    @Schema(description = "操作方 1教师 2家长")
    @TableField("operator_type")
    private Integer operatorType;

    @Schema(description = "接走人关系")
    @TableField("pickup_relation")
    private String pickupRelation;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "核验时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("verify_time")
    private LocalDateTime verifyTime;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}