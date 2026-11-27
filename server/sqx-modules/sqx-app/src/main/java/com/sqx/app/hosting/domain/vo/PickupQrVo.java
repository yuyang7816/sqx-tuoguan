package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 家长端接送二维码。
 */
@Data
public class PickupQrVo {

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

    @Schema(description = "关系")
    private String guardianRelation;

    @Schema(description = "二维码内容（教师扫码识别）")
    private String qrContent;

    @Schema(description = "提示文案")
    private String tip;
}
