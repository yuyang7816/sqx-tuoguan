package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;



/**
 * 班级ID
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PickupPageBo extends PageParam {
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "学生ID（家长端筛选）") private Long studentId;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "记录日期 yyyy-MM-dd") private String recordDate;
}
