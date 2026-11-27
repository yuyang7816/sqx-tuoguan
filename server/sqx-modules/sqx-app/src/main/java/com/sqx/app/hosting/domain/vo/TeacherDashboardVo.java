package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.util.List;



/**
 * 教师姓名
 */
@Data
public class TeacherDashboardVo {
    @Schema(description = "教师姓名") private String teacherName;
    @Schema(description = "教师头像") private String avatar;
    @Schema(description = "当前班级ID") private Long currentClassId;
    @Schema(description = "当前班级名称") private String currentClassName;
    @Schema(description = "当前学校ID") private Long schoolId;
    @Schema(description = "当前学校名称") private String schoolName;
    @Schema(description = "当前校区ID") private Long campusId;
    @Schema(description = "当前校区名称") private String campusName;
    @Schema(description = "当前年级ID") private Long gradeId;
    @Schema(description = "当前年级名称") private String gradeName;
    @Schema(description = "应到人数") private Integer totalStudents;
    @Schema(description = "已签到人数") private Integer checkedInCount;
    @Schema(description = "请假人数") private Integer leaveCount;
    @Schema(description = "待接送人数") private Integer pendingPickupCount;
    @Schema(description = "待批改作业数") private Integer pendingReviewCount;
    @Schema(description = "待核销错题数") private Integer pendingCorrectCount;
    @Schema(description = "未读消息数") private Integer unreadCount;
    @Schema(description = "负责班级") private List<ClassBriefVo> classes;
    @Schema(description = "待办提醒") private List<DashboardReminderVo> reminders;
    @Schema(description = "快捷入口") private List<DashboardShortcutVo> shortcuts;
}
