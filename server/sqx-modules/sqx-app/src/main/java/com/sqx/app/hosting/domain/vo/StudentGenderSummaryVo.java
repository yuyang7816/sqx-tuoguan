package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 学员性别统计。
 */
@Data
public class StudentGenderSummaryVo {
    @Schema(description = "学员总数")
    private Integer total;

    @Schema(description = "男生人数")
    private Integer boys;

    @Schema(description = "女生人数")
    private Integer girls;

    @Schema(description = "男生占比(%)")
    private BigDecimal boyRate;

    @Schema(description = "女生占比(%)")
    private BigDecimal girlRate;
}
