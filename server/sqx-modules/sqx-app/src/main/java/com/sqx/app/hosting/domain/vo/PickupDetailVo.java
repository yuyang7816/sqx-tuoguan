package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 接送核验详情。
 */
@Data
public class PickupDetailVo {

    @Schema(description = "接送请求ID")
    private Long pickupRequestId;

    @Schema(description = "学生ID")
    private Long studentId;

    @Schema(description = "学生姓名")
    private String studentName;

    @Schema(description = "班级名称")
    private String className;

    @Schema(description = "接送人ID")
    private Long guardianId;

    @Schema(description = "接送人姓名")
    private String guardianName;

    @Schema(description = "接送人关系")
    private String guardianRelation;

    @Schema(description = "接送人手机号")
    private String guardianPhone;

    @Schema(description = "授权类型：1长期 2临时 3单次")
    private Integer authType;

    @Schema(description = "授权类型文案")
    private String authTypeLabel;

    @Schema(description = "家长用户ID")
    private Long parentUserId;

    @Schema(description = "家长手机号")
    private String parentPhone;

    @Schema(description = "请求时间")
    private LocalDateTime requestTime;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "超时分钟数（相对离托截止时间）")
    private Integer overtimeMinutes;
}
