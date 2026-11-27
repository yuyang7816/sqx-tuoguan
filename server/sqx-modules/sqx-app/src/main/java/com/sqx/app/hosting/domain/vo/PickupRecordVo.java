package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;



/**
 * 记录ID
 */
@Data
public class PickupRecordVo {
    @Schema(description = "记录ID") private Long id;
    @Schema(description = "接送申请ID") private Long pickupRequestId;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "学员头像") private String studentAvatar;
    @Schema(description = "学号") private String studentNo;
    @Schema(description = "班级名称") private String className;
    @Schema(description = "接送人姓名") private String guardianName;
    @Schema(description = "申请状态码") private Integer status;
    @Schema(description = "申请状态文案") private String statusText;
    @Schema(description = "申请时间") private LocalDateTime requestTime;
    @Schema(description = "核验方式") private Integer verifyMethod;
    @Schema(description = "核验教师") private String verifyTeacherName;
    @Schema(description = "核验/完成时间") private LocalDateTime verifyTime;
    @Schema(description = "存档照片列表") private List<String> photoUrls;
    @Schema(description = "存档照片（兼容字段，等同 photoUrls 首张）") private String photoUrl;
    @Schema(description = "备注") private String remark;
}
