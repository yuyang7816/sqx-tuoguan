package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;



/**
 * 学生ID
 */
@Data
public class StudentBriefVo {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "姓名") private String name;
    @Schema(description = "学籍号") private String studentNo;
    @Schema(description = "拼音首字母") private String pinyinInitial;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "性别 1男 2女") private Integer sex;
    @Schema(description = "年级班级") private String grade;
    @Schema(description = "分组") private String groupName;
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
    @Schema(description = "教师用户ID") private Long teacherUserId;
    @Schema(description = "教师姓名") private String teacherName;
    @Schema(description = "教师手机号") private String teacherPhone;
    @Schema(description = "班级全部教师") private List<ClassTeacherBriefVo> teachers;
    @Schema(description = "学员状态码，见 StudentStatus") private Integer studentStatus;
    @Schema(description = "学员状态文案") private String studentStatusText;
    @Schema(description = "最新一条消息") private HostingMessageBriefVo latestMessage;
    @Schema(description = "合约到期日") private LocalDate contractExpire;
    @Schema(description = "合约剩余天数") private Long contractRemainingDays;
    @Schema(description = "套餐名称") private String packageName;
    @Schema(description = "合约状态文案") private String contractStatusText;
    @Schema(description = "是否需要选择/开通套餐（无生效合约且无管理端预选套餐时）") private Boolean needSelectPackage;
    @Schema(description = "待办作业数") private Integer pendingHomeworkCount;
    @Schema(description = "错题订正状态 1待订正 2已提交 3已通过 4再订正") private Integer correctStatus;
    @Schema(description = "错题订正状态文案") private String correctStatusText;
}
