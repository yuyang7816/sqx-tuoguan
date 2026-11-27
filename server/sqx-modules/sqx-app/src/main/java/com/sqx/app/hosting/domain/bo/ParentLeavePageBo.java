package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 家长端请假记录分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ParentLeavePageBo extends PageParam {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "状态筛选") private Integer status;
}
