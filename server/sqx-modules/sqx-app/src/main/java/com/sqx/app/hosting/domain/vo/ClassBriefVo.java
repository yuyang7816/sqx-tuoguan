package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;


/**
 * 班级简要信息（工作台负责班级卡片等）。
 */
@Data
public class ClassBriefVo {
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "学校ID") private Long schoolId;
    @Schema(description = "学校名称") private String schoolName;
    @Schema(description = "年级ID") private Long gradeId;
    @Schema(description = "年级名称") private String gradeName;
    @Schema(description = "学生人数") private Integer studentCount;
    @Schema(description = "班级启用状态 1启用 2停用") private Integer status;
    @Schema(description = "是否当前选中班级") private Boolean current;
    @Schema(description = "学员头像列表（用于工作台展示）") private List<String> studentAvatars;

    @Schema(description = "今日已签到人数") private Integer checkedInCount;
    @Schema(description = "展示状态文案，如全员入托中/未开始") private String statusText;
    @Schema(description = "卡片主题 orange|blue") private String theme;
    @Schema(description = "底部摘要，如等今日已全部签到") private String summaryNote;
    @Schema(description = "是否展示学员头像组") private Boolean showAvatars;
    @Schema(description = "今日上课开始时间 HH:mm") private String classStartTime;
    @Schema(description = "班主任/任课教师姓名") private String teacherName;
}
