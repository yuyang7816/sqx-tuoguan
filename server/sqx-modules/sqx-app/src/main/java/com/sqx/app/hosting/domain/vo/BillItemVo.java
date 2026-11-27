package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;



/**
 * 明细名称
 */
@Data
public class BillItemVo {
    @Schema(description = "明细名称") private String itemName;
    @Schema(description = "金额") private BigDecimal amount;
    @Schema(description = "备注") private String remark;
}
