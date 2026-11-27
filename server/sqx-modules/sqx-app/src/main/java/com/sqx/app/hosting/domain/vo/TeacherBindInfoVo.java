package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 教师绑定信息。
 */
@Data
public class TeacherBindInfoVo {
    @Schema(description = "教师资料ID") private Long teacherId;
    @Schema(description = "教师用户ID") private Long teacherUserId;
    @Schema(description = "教师姓名") private String teacherName;
    @Schema(description = "手机号") private String phone;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "当前学校ID") private Long schoolId;
    @Schema(description = "当前学校名称") private String schoolName;
    @Schema(description = "当前校区ID") private Long campusId;
    @Schema(description = "当前校区名称") private String campusName;
    @Schema(description = "当前班级ID") private Long currentClassId;
    @Schema(description = "当前班级名称") private String currentClassName;
    @Schema(description = "绑定班级列表") private List<ClassBriefVo> classes;
    @Schema(description = "组织架构详情") private List<OrgHierarchyVo> bindDetails;
}
