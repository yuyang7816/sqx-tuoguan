package com.sqx.app.hosting.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;



/**
 * 学生资料，对应数据表 `student_profile`。
 */
@Getter
@Setter
@TableName("student_profile")
@Schema(name = "StudentProfile", description = "学生资料")
public class StudentProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "学生ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "机构ID")
    @TableField("institution_id")
    private Long institutionId;

    @Schema(description = "校区ID")
    @TableField("campus_id")
    private Long campusId;

    @Schema(description = "年级ID")
    @TableField("grade_id")
    private Long gradeId;

    @Schema(description = "当前班级ID")
    @TableField("class_id")
    private Long classId;

    @Schema(description = "姓名")
    @TableField("name")
    private String name;

    @Schema(description = "学籍号")
    @TableField("student_no")
    private String studentNo;

    @Schema(description = "头像")
    @TableField("avatar")
    private String avatar;

    @Schema(description = "性别 1男 2女")
    @TableField("sex")
    private Integer sex;

    @Schema(description = "生日")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("birthday")
    private LocalDate birthday;

    @Schema(description = "身高cm")
    @TableField("height")
    private BigDecimal height;

    @Schema(description = "体重kg")
    @TableField("weight")
    private BigDecimal weight;

    @Schema(description = "年级班级描述")
    @TableField("grade")
    private String grade;

    @Schema(description = "托管分组")
    @TableField("group_name")
    private String groupName;

    @Schema(description = "积分")
    @TableField("points")
    private Integer points;

    @Schema(description = "老师评语")
    @TableField("comment")
    private String comment;

    @Schema(description = "过敏史")
    @TableField("allergy_history")
    private String allergyHistory;

    @Schema(description = "特殊禁忌/健康备注")
    @TableField("health_note")
    private String healthNote;

    @Schema(description = "合约到期日")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @TableField("contract_expire")
    private LocalDate contractExpire;

    @Schema(description = "套餐名称")
    @TableField("package_name")
    private String packageName;

    @Schema(description = "状态 1在校 2离校 3休学")
    @TableField("status")
    private Integer status;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private java.time.LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    private java.time.LocalDateTime updateTime;
}