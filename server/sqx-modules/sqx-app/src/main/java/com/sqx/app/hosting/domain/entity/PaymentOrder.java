package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 支付单，对应数据表 `payment_order`。
 */
@Getter
@Setter
@TableName("payment_order")
@Schema(name = "PaymentOrder", description = "支付单")
public class PaymentOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "支付单号")
    @TableField("pay_no")
    private String payNo;

    @Schema(description = "账单ID")
    @TableField("bill_id")
    private Long billId;

    @Schema(description = "家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "支付金额")
    @TableField("amount")
    private BigDecimal amount;

    @Schema(description = "支付渠道")
    @TableField("channel")
    private String channel;

    @Schema(description = "第三方交易号")
    @TableField("trade_no")
    private String tradeNo;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}