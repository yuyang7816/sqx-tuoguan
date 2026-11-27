package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付结果查询响应。
 */
@Data
public class HostingPayResultVo {
    @Schema(description = "账单ID") private Long billId;
    @Schema(description = "支付单号") private String payNo;
    @Schema(description = "账单状态") private Integer billStatus;
    @Schema(description = "账单状态文案") private String billStatusText;
    @Schema(description = "支付单状态") private Integer paymentStatus;
    @Schema(description = "支付单状态文案") private String paymentStatusText;
    @Schema(description = "是否已支付") private Boolean paid;
    @Schema(description = "支付金额") private BigDecimal amount;
    @Schema(description = "支付渠道") private String channel;
    @Schema(description = "支付时间") private LocalDateTime payTime;
}
