package com.sqx.app.hosting.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;


/**
 * 学生ID
 */
@Data
public class LeaveApplyBo {
    @NotNull
    @Schema(description = "学生ID")
    private Long studentId;
    @NotNull
    @Schema(description = "请假类型")
    private Integer leaveType;
    @NotNull
    @Schema(description = "开始时间")
    private LocalDateTime startTime;
    @NotNull
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
    @NotBlank
    @Schema(description = "请假原因")
    private String reason;
    @Schema(description = "证明材料URL，逗号分隔")
    private String attachmentUrls;
}
