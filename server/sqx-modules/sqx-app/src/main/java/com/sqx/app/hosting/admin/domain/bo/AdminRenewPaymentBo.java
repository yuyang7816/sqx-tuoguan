package com.sqx.app.hosting.admin.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理端续费账单录入请求。
 */
@Getter
@Setter
@Schema(name = "AdminRenewPaymentBo", description = "管理端续费账单录入")
public class AdminRenewPaymentBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @NotNull(message = "套餐ID不能为空")
    @Schema(description = "服务套餐ID")
    private Long packageId;

    @NotNull(message = "应付金额不能为空")
    @Schema(description = "应付金额")
    private BigDecimal amount;

    @Schema(description = "优惠金额")
    private BigDecimal discountAmount;

    @NotNull(message = "实付金额不能为空")
    @Schema(description = "实付金额")
    private BigDecimal actualAmount;

    @NotNull(message = "续费服务开始日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "续费服务开始日期")
    private LocalDate serviceStartDate;

    @NotNull(message = "续费服务结束日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "续费服务结束日期")
    private LocalDate serviceEndDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "缴费截止时间，默认14天后")
    private LocalDateTime deadline;

    @Schema(description = "账单标题，默认取套餐名称")
    private String title;
}
