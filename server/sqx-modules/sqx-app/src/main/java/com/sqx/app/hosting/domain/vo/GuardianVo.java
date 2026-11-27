package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * 监护人ID
 */
@Data
public class GuardianVo {
    @Schema(description = "监护人ID") private Long guardianId;
    @Schema(description = "姓名") private String name;
    @Schema(description = "关系") private String relation;
    @Schema(description = "手机号") private String phone;
    @Schema(description = "头像") private String avatar;
}
