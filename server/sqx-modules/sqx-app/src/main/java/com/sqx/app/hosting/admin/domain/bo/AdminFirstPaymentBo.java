package com.sqx.app.hosting.admin.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理端首次缴费录入请求。
 */
@Getter
@Setter
@Schema(name = "AdminFirstPaymentBo", description = "管理端首次缴费录入")
public class AdminFirstPaymentBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @NotBlank(message = "家长手机号不能为空")
    @Schema(description = "家长手机号")
    private String parentPhone;

    @Schema(description = "家长姓名")
    private String parentName;

    @Schema(description = "亲子关系")
    private String parentRelation;

    @Schema(description = "家长头像")
    private String parentAvatar;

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

    @NotNull(message = "服务开始日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "服务开始日期")
    private LocalDate serviceStartDate;

    @NotNull(message = "服务结束日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Schema(description = "服务结束日期")
    private LocalDate serviceEndDate;

    @Schema(description = "支付渠道，如：线下现金、线下微信")
    private String payChannel;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "支付时间，默认当前时间")
    private LocalDateTime payTime;

    @Schema(description = "账单标题，默认取套餐名称")
    private String title;
}
