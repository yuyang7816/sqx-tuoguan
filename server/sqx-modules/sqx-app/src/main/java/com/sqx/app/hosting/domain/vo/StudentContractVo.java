package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 学员托管合约信息。
 */
@Data
public class StudentContractVo {

    @Schema(description = "合约ID")
    private Long contractId;

    @Schema(description = "套餐ID")
    private Long packageId;

    @Schema(description = "套餐名称")
    private String packageName;

    @Schema(description = "账单ID")
    private Long billId;

    @Schema(description = "合约状态 1待支付 2生效 3已过期")
    private Integer status;

    @Schema(description = "合约状态文案")
    private String statusText;

    @Schema(description = "套餐原价")
    private BigDecimal packagePrice;

    @Schema(description = "机构优惠金额")
    private BigDecimal discountAmount;

    @Schema(description = "应付金额")
    private BigDecimal payAmount;

    @Schema(description = "生效日期")
    private LocalDate startDate;

    @Schema(description = "到期日期")
    private LocalDate expireDate;

    @Schema(description = "剩余天数")
    private Long remainingDays;

    @Schema(description = "服务周期展示，yyyy-MM-dd ~ yyyy-MM-dd")
    private String servicePeriod;

    @Schema(description = "计费周期标签（套餐配置，如：学期）")
    private String periodLabel;

    @Schema(description = "本合约实际有效天数（按起止日计算）")
    private Integer durationDays;

    @Schema(description = "套餐模板有效天数")
    private Integer packageDurationDays;
}
