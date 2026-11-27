package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 组织架构层级信息（学校/年级/班级/教师）。
 */
@Data
public class OrgHierarchyVo {
    @Schema(description = "学校ID") private Long schoolId;
    @Schema(description = "学校名称") private String schoolName;
    @Schema(description = "学校地址") private String schoolAddress;
    @Schema(description = "学校经度") private java.math.BigDecimal schoolLongitude;
    @Schema(description = "学校纬度") private java.math.BigDecimal schoolLatitude;
    @Schema(description = "学校联系电话") private String schoolPhone;
    @Schema(description = "年级ID") private Long gradeId;
    @Schema(description = "年级名称") private String gradeName;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "班主任用户ID（无班主任时取第一位教师）") private Long teacherUserId;
    @Schema(description = "班主任姓名") private String teacherName;
    @Schema(description = "班主任手机号") private String teacherPhone;
    @Schema(description = "班级全部教师") private List<ClassTeacherBriefVo> teachers;
}
