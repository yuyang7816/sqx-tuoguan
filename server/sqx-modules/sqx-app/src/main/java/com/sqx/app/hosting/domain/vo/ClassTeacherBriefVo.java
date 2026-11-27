package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 班级关联教师简要信息。
 */
@Data
public class ClassTeacherBriefVo {
    @Schema(description = "教师档案ID")
    private Long teacherId;
    @Schema(description = "教师用户ID")
    private Long teacherUserId;
    @Schema(description = "教师姓名")
    private String teacherName;
    @Schema(description = "教师手机号")
    private String teacherPhone;
    @Schema(description = "是否班主任 1是 0否")
    private Integer isHead;
}
