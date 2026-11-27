package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;



/**
 * 班级ID
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ClassDatePageBo extends PageParam {
    @Schema(description = "班级ID")
    private Long classId;
    @Schema(description = "考勤日期")
    private LocalDate attendanceDate;
    @Schema(description = "学员状态筛选，传 StudentStatus 状态码")
    private Integer studentStatus;
    @Schema(description = "学生姓名搜索")
    private String keyword;
}
