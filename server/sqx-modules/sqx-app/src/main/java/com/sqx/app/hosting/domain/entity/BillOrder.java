package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 账单，对应数据表 `bill_order`。
 */
@Getter
@Setter
@TableName("bill_order")
@Schema(name = "BillOrder", description = "账单")
public class BillOrder implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "账单编号")
    @TableField("bill_no")
    private String billNo;

    @Schema(description = "学生ID")
    @TableField("student_id")
    private Long studentId;

    @Schema(description = "家长用户ID")
    @TableField("parent_user_id")
    private Long parentUserId;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "费用类型")
    @TableField("fee_type")
    private String feeType;

    @Schema(description = "关联套餐ID")
    @TableField("package_id")
    private Long packageId;

    @Schema(description = "账期")
    @TableField("bill_period")
    private String billPeriod;

    @Schema(description = "账单标题")
    @TableField("title")
    private String title;

    @Schema(description = "应收金额")
    @TableField("amount")
    private BigDecimal amount;

    @Schema(description = "优惠金额")
    @TableField("discount_amount")
    private BigDecimal discountAmount;

    @Schema(description = "实收金额")
    @TableField("actual_amount")
    private BigDecimal actualAmount;

    @Schema(description = "状态")
    @TableField("status")
    private Integer status;

    @Schema(description = "截止时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("deadline")
    private LocalDateTime deadline;

    @Schema(description = "支付时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField("pay_time")
    private LocalDateTime payTime;

    @Schema(description = "支付方式")
    @TableField("pay_channel")
    private String payChannel;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}