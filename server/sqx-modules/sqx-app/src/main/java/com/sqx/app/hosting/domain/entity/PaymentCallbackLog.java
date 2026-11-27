package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 支付回调日志，对应数据表 `payment_callback_log`。
 */
@Getter
@Setter
@TableName("payment_callback_log")
@Schema(name = "PaymentCallbackLog", description = "支付回调日志")
public class PaymentCallbackLog implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "支付单号")
    @TableField("pay_no")
    private String payNo;

    @Schema(description = "支付渠道")
    @TableField("channel")
    private String channel;

    @Schema(description = "回调内容")
    @TableField("callback_body")
    private String callbackBody;

    @Schema(description = "处理状态")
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