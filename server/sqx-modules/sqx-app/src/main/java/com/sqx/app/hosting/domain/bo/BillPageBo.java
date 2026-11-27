package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;



/**
 * 学生ID
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BillPageBo extends PageParam {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "账单状态") private Integer status;
}
