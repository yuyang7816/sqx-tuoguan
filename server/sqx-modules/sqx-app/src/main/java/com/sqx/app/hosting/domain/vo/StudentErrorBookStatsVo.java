package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class StudentErrorBookStatsVo {
    @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "学生姓名") private String studentName;
    @Schema(description = "头像") private String avatar;
    @Schema(description = "班级") private String className;
    @Schema(description = "错题总数") private Integer totalCount;
    @Schema(description = "本周新增") private Integer weekNewCount;
    @Schema(description = "科目分布") private List<ErrorBookStatItemVo> subjectStats;
    @Schema(description = "知识点分布") private List<ErrorBookStatItemVo> knowledgePointStats;
    @Schema(description = "错误原因分布") private List<ErrorBookStatItemVo> wrongReasonStats;
}
