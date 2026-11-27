package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 教师端分享邀请信息。
 */
@Data
public class TeacherShareInfoVo {
    @Schema(description = "邀请码")
    private String invitationCode;

    @Schema(description = "分享标题")
    private String title;

    @Schema(description = "分享描述")
    private String desc;

    @Schema(description = "分享链接")
    private String link;

    @Schema(description = "小程序分享路径")
    private String path;

    @Schema(description = "邀请二维码图片地址")
    private String qrUrl;

    @Schema(description = "亮点文案")
    private List<String> highlights;
}
