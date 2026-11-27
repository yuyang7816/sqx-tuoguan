package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 教师负责班级按年级分组。
 */
@Data
public class TeacherGradeClassGroupVo {
    @Schema(description = "年级ID")
    private Long gradeId;

    @Schema(description = "年级名称")
    private String gradeName;

    @Schema(description = "年级下班级列表")
    private List<ClassBriefVo> classes;
}
