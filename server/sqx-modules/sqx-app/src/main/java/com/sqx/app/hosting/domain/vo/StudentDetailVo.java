package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;



/**
 * 学生ID
 */
@Data
public class StudentDetailVo {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "姓名") private String name;
    @Schema(description = "学籍号") private String studentNo;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "性别") private Integer sex;
    @Schema(description = "生日") private LocalDate birthday;
    @Schema(description = "身高cm") private BigDecimal height;
    @Schema(description = "体重kg") private BigDecimal weight;
    @Schema(description = "年级班级") private String grade;
    @Schema(description = "分组") private String groupName;
    @Schema(description = "积分") private Integer points;
    @Schema(description = "老师评语") private String comment;
    @Schema(description = "过敏史") private String allergyHistory;
    @Schema(description = "特殊禁忌/健康备注") private String healthNote;
    @Schema(description = "套餐名称") private String packageName;
    @Schema(description = "合约到期日") private LocalDate contractExpire;
    @Schema(description = "合约剩余天数") private Long contractRemainingDays;
    @Schema(description = "托管合约") private StudentContractVo contract;
    @Schema(description = "学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "学员状态文案") private String studentStatusText;
    @Schema(description = "当前请假开始时间") private java.time.LocalDateTime currentLeaveStartTime;
    @Schema(description = "当前请假结束时间") private java.time.LocalDateTime currentLeaveEndTime;
    @Schema(description = "当前请假类型") private Integer currentLeaveType;
    @Schema(description = "当前请假类型文案") private String currentLeaveTypeText;
    @Schema(description = "班级ID") private Long classId;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "年级ID") private Long gradeId;
    @Schema(description = "年级名称") private String gradeName;
    @Schema(description = "学校ID") private Long schoolId;
    @Schema(description = "学校名称") private String schoolName;
    @Schema(description = "学校地址") private String schoolAddress;
    @Schema(description = "学校经度") private java.math.BigDecimal schoolLongitude;
    @Schema(description = "学校纬度") private java.math.BigDecimal schoolLatitude;
    @Schema(description = "学校联系电话") private String schoolPhone;
    @Schema(description = "教师姓名") private String teacherName;
    @Schema(description = "教师手机号") private String teacherPhone;
    @Schema(description = "主家长用户ID") private Long primaryParentUserId;
    @Schema(description = "组织架构信息") private OrgHierarchyVo orgInfo;
    @Schema(description = "监护人列表") private List<GuardianVo> guardians;
    @Schema(description = "待办作业数") private Integer pendingHomeworkCount;
}
