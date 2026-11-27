package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 请假单ID
 */
@Data
public class LeaveApproveBo {
    @NotNull @Schema(description = "请假单ID") private Long leaveId;
    @NotNull @Schema(description = "是否通过 true通过 false拒绝") private Boolean approved;
    @Schema(description = "审批备注") private String approveRemark;
}
