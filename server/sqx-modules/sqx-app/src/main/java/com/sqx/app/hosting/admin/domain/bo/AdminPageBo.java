package com.sqx.app.hosting.admin.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 管理端通用分页查询
 */
@Getter
@Setter
@Schema(name = "AdminPageBo", description = "管理端通用分页查询")
public class AdminPageBo extends PageParam {

    @Schema(description = "学校名称")
    private String schoolName;

    @Schema(description = "教师名称")
    private String teacherName;

    @Schema(description = "班级名称")
    private String className;

    @Schema(description = "学员名称")
    private String studentName;

    @Schema(description = "家长名称")
    private String parentName;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "关键词")
    private String keyword;

    @Schema(description = "配置类型")
    private String configType;

    @Schema(description = "开始时间")
    private String startTime;

    @Schema(description = "结束时间")
    private String endTime;

    @Schema(description = "机构ID")
    private Long institutionId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "年级ID")
    private Long gradeId;

    @Schema(description = "教师ID")
    private Long teacherId;

    @Schema(description = "班级ID")
    private Long classId;

    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "家长ID")
    private Long parentId;

    @Schema(description = "作业ID")
    private Long homeworkId;

    @Schema(description = "错题ID")
    private Long mistakeId;

    @Schema(description = "群编号")
    private String groupNo;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "支付用户")
    private String payUser;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "认证方式")
    private String authType;

    @Schema(description = "科目")
    private String subject;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "知识点")
    private String knowledgePoint;

    @Schema(description = "题型")
    private String questionType;

    @Schema(description = "题目标题")
    private String questionTitle;
}
