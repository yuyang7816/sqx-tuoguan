package com.sqx.app.hosting.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;



/**
 * 用户积分明细，对应数据表 `user_integral_detail`。
 */
@Getter
@Setter
@TableName("user_integral_detail")
@Schema(name = "UserIntegralDetail", description = "用户积分明细")
public class UserIntegralDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "说明")
    @TableField("content")
    private String content;

    @Schema(description = "类型 1增加 2减少")
    @TableField("type")
    private Integer type;

    @Schema(description = "积分数量")
    @TableField("num")
    private Integer num;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
