package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 家长发起接送请求。
 */
@Data
public class ParentPickupRequestBo {
    @NotNull @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "接送人ID") private Long guardianId;
    @Schema(description = "备注") private String remark;
}
