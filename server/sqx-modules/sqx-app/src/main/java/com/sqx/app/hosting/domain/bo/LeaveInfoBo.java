package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 请假详情查询参数。
 */
@Data
public class LeaveInfoBo {

    @NotNull
    @Schema(description = "请假单ID")
    private Long leaveId;
}
