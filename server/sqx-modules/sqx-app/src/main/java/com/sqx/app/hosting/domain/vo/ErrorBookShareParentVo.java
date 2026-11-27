package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 错题练习卷可通知的家长候选人。
 */
@Data
public class ErrorBookShareParentVo {

    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "学员姓名")
    private String studentName;

    @Schema(description = "家长用户ID")
    private Long parentUserId;

    @Schema(description = "家长姓名")
    private String parentName;

    @Schema(description = "家长手机号")
    private String parentPhone;

    @Schema(description = "关系")
    private String relation;

    @Schema(description = "是否主家长")
    private Boolean primary;
}
