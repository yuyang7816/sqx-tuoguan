package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;



/**
 * 科目
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class WrongQuestionPageBo extends PageParam {
    @Schema(description = "科目") private String subject;
    @Schema(description = "年级") private String grade;
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "关键词") private String keyword;
    @Schema(description = "题型") private String questionType;
    @Schema(description = "知识点") private String knowledgePoint;
    @Schema(description = "错误原因") private String wrongReason;
    @Schema(description = "创建时间起") private String startTime;
    @Schema(description = "创建时间止") private String endTime;
    @Schema(description = "状态 1正常 2已归档") private Integer status;
    @Schema(description = "是否包含已归档") private Boolean includeArchived;
    @Schema(description = "订正状态 1待订正 2已提交 3已通过 4再订正") private Integer correctStatus;
}
