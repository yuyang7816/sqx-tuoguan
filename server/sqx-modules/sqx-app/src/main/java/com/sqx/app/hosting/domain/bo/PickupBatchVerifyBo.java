package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 教师批量确认接走。
 */
@Data
public class PickupBatchVerifyBo {
    @NotEmpty @Schema(description = "接送请求ID列表") private List<Long> pickupRequestIds;
    @Schema(description = "备注") private String remark;
}
