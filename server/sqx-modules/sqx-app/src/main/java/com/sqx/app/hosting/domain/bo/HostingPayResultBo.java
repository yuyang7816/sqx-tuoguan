package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 支付结果查询入参。
 */
@Data
public class HostingPayResultBo {
    @Schema(description = "账单ID") private Long billId;
    @Schema(description = "支付单号") private String payNo;
}
