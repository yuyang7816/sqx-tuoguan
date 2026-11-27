package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 教师端班级学员列表。
 */
@Data
public class TeacherStudentListVo {
    @Schema(description = "当前班级ID")
    private Long classId;

    @Schema(description = "当前班级名称")
    private String className;

    @Schema(description = "当前年级名称")
    private String gradeName;

    @Schema(description = "性别统计")
    private StudentGenderSummaryVo summary;

    @Schema(description = "按首字母分组的学员列表")
    private List<StudentLetterGroupVo> groups;
}
