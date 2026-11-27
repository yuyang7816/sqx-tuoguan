package com.sqx.app.hosting.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 教师端修改学员请求。
 */
@Data
public class TeacherStudentUpdateBo {

    @NotNull(message = "学员ID不能为空")
    @Schema(description = "学员ID")
    private Long studentId;

    @Schema(description = "学员姓名")
    private String name;

    @Schema(description = "头像URL")
    private String avatar;

    @Schema(description = "性别 1男/2女")
    private Integer sex;

    @Schema(description = "家长头像URL")
    private String parentAvatar;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "班级名称")
    private String className;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "过敏史")
    private String allergyHistory;

    @Schema(description = "特殊禁忌/健康备注")
    private String healthNote;

    @Schema(description = "生日")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate birthday;

    @Schema(description = "身高cm")
    private BigDecimal height;

    @Schema(description = "体重kg")
    private BigDecimal weight;

    @Schema(description = "当前班级ID")
    private Long classId;

}
