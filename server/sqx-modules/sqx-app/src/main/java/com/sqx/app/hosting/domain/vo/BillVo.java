package com.sqx.app.hosting.domain.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;



/**
 * 账单ID
 */
@Data
public class BillVo {
    @Schema(description = "账单ID") private Long id;
    @Schema(description = "账单编号") private String billNo;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "学校名称") private String schoolName;
    @Schema(description = "费用类型") private String feeType;
    @Schema(description = "账期") private String billPeriod;
    @Schema(description = "标题") private String title;
    @Schema(description = "应收金额") private BigDecimal amount;
    @Schema(description = "优惠金额") private BigDecimal discountAmount;
    @Schema(description = "实收金额") private BigDecimal actualAmount;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "账单日期") @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") private LocalDateTime billDate;
    @Schema(description = "截止时间") @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") private LocalDateTime deadline;
    @Schema(description = "支付时间") @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") private LocalDateTime payTime;
    @Schema(description = "支付方式") private String payChannel;
    @Schema(description = "创建时间") @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") private LocalDateTime createTime;
    @Schema(description = "是否限时优惠中") private Boolean limitedOffer;
    @Schema(description = "明细") private List<BillItemVo> items;
}
