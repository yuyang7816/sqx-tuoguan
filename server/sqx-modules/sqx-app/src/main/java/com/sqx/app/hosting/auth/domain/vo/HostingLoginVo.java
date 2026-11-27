package com.sqx.app.hosting.auth.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * token
 */
@Data
public class HostingLoginVo {

    @Schema(description = "token")
    private String token;

    @Schema(description = "token过期时间")
    private Long expire;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "角色类型 1家长 2教师")
    private Integer roleType;

    @Schema(description = "姓名")
    private String name;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "当前班级ID（教师）")
    private Long currentClassId;

    @Schema(description = "微信 openId（小程序优先 maOpenId，其次 mpOpenId）")
    private String openId;
}
