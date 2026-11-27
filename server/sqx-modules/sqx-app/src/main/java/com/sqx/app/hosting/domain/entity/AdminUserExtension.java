package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理端用户扩展档案，对应数据表 `admin_user_extension`。
 */
@Getter
@Setter
@TableName("admin_user_extension")
@Schema(name = "AdminUserExtension", description = "管理端用户扩展档案")
public class AdminUserExtension implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "生日")
    @TableField("birthday")
    private LocalDate birthday;

    @Schema(description = "支付宝账号")
    @TableField("zhi_fu_bao")
    private String zhiFuBao;

    @Schema(description = "支付宝姓名")
    @TableField("zhi_fu_bao_name")
    private String zhiFuBaoName;

    @Schema(description = "商家收益")
    @TableField("shop_money")
    private BigDecimal shopMoney;

    @Schema(description = "保证金")
    @TableField("cash_deposit")
    private BigDecimal cashDeposit;

    @Schema(description = "信用分")
    @TableField("credit_score")
    private Integer creditScore;

    @Schema(description = "创作次数")
    @TableField("create_count")
    private Integer createCount;

    @Schema(description = "会员等级索引")
    @TableField("vip_index")
    private Integer vipIndex;

    @Schema(description = "周期卡ID")
    @TableField("vip_card_id")
    private Long vipCardId;

    @Schema(description = "是否首充卡用户 0否 1是")
    @TableField("is_pay_user")
    private Integer isPayUser;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
