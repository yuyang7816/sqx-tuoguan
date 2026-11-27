package com.sqx.app.hosting.domain.vo;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;



/**
 * 家长端缴费中心汇总数据。
 */
@Data
public class ParentPaymentBillsVo {
    @Schema(description = "待缴费用总额")
    private BigDecimal pendingAmount;

    @Schema(description = "待缴账单最近更新时间（取最近创建时间）")
    private LocalDateTime pendingLatestUpdateTime;

    @Schema(description = "本年累计支付金额")
    private BigDecimal yearPaidAmount;

    @Schema(description = "本年支付成功笔数")
    private Integer successBillCount;

    @Schema(description = "未缴账单列表")
    private List<BillVo> unpaidBills;

    @Schema(description = "历史记录（已支付，分页）")
    private IPage<BillVo> historyBills;
}
