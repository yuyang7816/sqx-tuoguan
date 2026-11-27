package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;



/**
 * 请假单ID
 */
@Data
public class LeaveVo {
    @Schema(description = "请假单ID") private Long id;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "学籍号") private String studentNo;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "请假类型") private Integer leaveType;
    @Schema(description = "开始时间") private LocalDateTime startTime;
    @Schema(description = "结束时间") private LocalDateTime endTime;
    @Schema(description = "原因") private String reason;
    @Schema(description = "附件") private String attachmentUrls;
    @Schema(description = "状态") private Integer status;
    @Schema(description = "审批备注") private String approveRemark;
    @Schema(description = "审批时间") private LocalDateTime approveTime;
}
