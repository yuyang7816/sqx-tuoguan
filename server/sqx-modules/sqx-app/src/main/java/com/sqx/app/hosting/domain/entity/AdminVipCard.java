package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 周期卡配置，对应数据表 `admin_vip_card`。
 */
@Getter
@Setter
@TableName("admin_vip_card")
@Schema(name = "AdminVipCard", description = "周期卡配置")
public class AdminVipCard implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "周期卡名称")
    @TableField("card_name")
    private String cardName;

    @Schema(description = "有效天数")
    @TableField("days")
    private Integer days;

    @Schema(description = "状态 1启用 0停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private LocalDateTime updateTime;
}
