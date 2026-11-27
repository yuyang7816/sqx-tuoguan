package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 家长绑定孩子请求。
 */
@Data
public class ParentBindChildBo {
    @Schema(description = "孩子姓名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "孩子姓名不能为空")
    private String studentName;

    @Schema(description = "班级ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "班级ID不能为空")
    private Long classId;

    @Schema(description = "学籍号")
    private String studentNo;

    @Schema(description = "性别 1男 2女")
    private Integer sex;

    @Schema(description = "学员头像URL")
    private String avatar;

    @Schema(description = "与孩子关系")
    private String relation;
}
