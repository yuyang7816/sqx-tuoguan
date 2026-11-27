package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 托管服务项目，对应数据表 `service_project`。
 */
@Getter
@Setter
@TableName("service_project")
@Schema(name = "ServiceProject", description = "托管服务项目")
public class ServiceProject implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "项目名称")
    @TableField("project_name")
    private String projectName;

    @Schema(description = "套餐描述")
    @TableField("description")
    private String description;

    @Schema(description = "项目价格")
    @TableField("project_price")
    private BigDecimal projectPrice;

    @Schema(description = "有效天数")
    @TableField("duration_days")
    private Integer durationDays;

    @Schema(description = "周期标签")
    @TableField("period_label")
    private String periodLabel;

    @Schema(description = "状态 1启用 0停用")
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
