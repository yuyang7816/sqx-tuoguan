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
public class HomeworkPageBo extends PageParam {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "截止日期起，格式 yyyy-MM-dd") private String startTime;
    @Schema(description = "截止日期止，格式 yyyy-MM-dd") private String endTime;
}
