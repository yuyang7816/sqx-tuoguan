package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 家长端自助续费下单结果。
 */
@Data
public class ParentSelfRenewVo {

    @Schema(description = "账单ID")
    private Long billId;

    @Schema(description = "账单编号")
    private String billNo;

    @Schema(description = "是否复用已有待缴账单")
    private Boolean reused;
}
