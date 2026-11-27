package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师端学员分页查询（选人/搜索场景）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TeacherStudentPageBo extends PageParam {

    @Schema(description = "班级ID，不传则使用教师当前选中班级")
    private Long classId;

    @Schema(description = "关键词，匹配姓名或学籍号")
    private String keyword;

    @Schema(description = "筛选范围：all=全班，homework=仅可布置作业学员（已缴费且当日未缺勤/请假）")
    private String scope;
}
