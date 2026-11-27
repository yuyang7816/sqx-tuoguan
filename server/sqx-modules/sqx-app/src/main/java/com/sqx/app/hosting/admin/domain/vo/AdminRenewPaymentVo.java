package com.sqx.app.hosting.admin.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端续费账单录入结果。
 */
@Getter
@Setter
@Schema(name = "AdminRenewPaymentVo", description = "续费账单录入结果")
public class AdminRenewPaymentVo {

    @Schema(description = "账单ID")
    private Long billId;

    @Schema(description = "账单编号")
    private String billNo;

    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "家长用户ID")
    private Long parentUserId;
}
