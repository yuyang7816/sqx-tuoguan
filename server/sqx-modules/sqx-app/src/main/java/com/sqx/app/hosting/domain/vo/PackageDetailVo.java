package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 托管套餐详情。
 */
@Data
public class PackageDetailVo {

    @Schema(description = "套餐ID")
    private Long packageId;

    @Schema(description = "套餐名称")
    private String packageName;

    @Schema(description = "套餐描述")
    private String description;

    @Schema(description = "套餐价格")
    private BigDecimal price;

    @Schema(description = "周期标签")
    private String periodLabel;

    @Schema(description = "有效天数")
    private Integer durationDays;
}
