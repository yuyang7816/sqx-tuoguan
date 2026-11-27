package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 接送请求ID
 */
@Data
public class PickupVerifyBo {
    @NotNull @Schema(description = "接送请求ID") private Long pickupRequestId;
    @NotNull @Schema(description = "核验方式") private Integer verifyMethod;
    @Schema(description = "存档照片（兼容：可传单张、逗号分隔多图或 JSON 数组字符串）") private String photoUrl;
    @Schema(description = "存档照片列表（教师确认接走必填，推荐传此字段保存全部图片）") private java.util.List<String> photoUrls;
    @Schema(description = "备注") private String remark;
}
