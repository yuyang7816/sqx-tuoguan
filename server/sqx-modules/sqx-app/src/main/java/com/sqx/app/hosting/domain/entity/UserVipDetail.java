package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户会员值明细，对应数据表 `user_vip_detail`。
 */
@Getter
@Setter
@TableName("user_vip_detail")
@Schema(name = "UserVipDetail", description = "用户会员值明细")
public class UserVipDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "分类")
    @TableField("classify")
    private Integer classify;

    @Schema(description = "会员值")
    @TableField("money")
    private BigDecimal money;

    @Schema(description = "关联订单号")
    @TableField("orders_no")
    private String ordersNo;

    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
