package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 客服联系信息。
 */
@Data
public class SupportContactVo {
    @Schema(description = "客服电话") private String phone;
    @Schema(description = "客服微信") private String wechat;
    @Schema(description = "客服邮箱") private String email;
    @Schema(description = "服务时间") private String serviceTime;
}
