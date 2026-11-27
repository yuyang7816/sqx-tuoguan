package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 意见反馈/投诉提交。
 */
@Data
public class HostingFeedbackBo {
    @NotNull(message = "角色类型不能为空")
    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;

    @Schema(description = "类别 1反馈(默认) 2投诉")
    private Integer category;

    @NotBlank(message = "反馈类型不能为空")
    @Schema(description = "反馈/投诉类型")
    private String type;

    @NotBlank(message = "反馈内容不能为空")
    @Schema(description = "反馈内容")
    private String content;

    @Schema(description = "联系方式")
    private String contact;

    @Schema(description = "图片URL，逗号分隔")
    private String image;

    @Schema(description = "被投诉用户ID（投诉时可选）")
    private Long targetUserId;

    @Schema(description = "被投诉用户名称（投诉时可选）")
    private String targetUserName;
}
