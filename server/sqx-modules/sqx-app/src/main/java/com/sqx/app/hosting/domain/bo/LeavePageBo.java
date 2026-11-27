package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;



/**
 * 状态筛选
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LeavePageBo extends PageParam {
    @Schema(description = "状态筛选") private Integer status;
    @Schema(description = "班级ID") private Long classId;
}
