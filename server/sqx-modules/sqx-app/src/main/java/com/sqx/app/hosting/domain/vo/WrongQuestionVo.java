package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;



/**
 * 错题ID
 */
@Data
public class WrongQuestionVo {
    @Schema(description = "错题ID") private Long id;
    @Schema(description = "题目内容") private String title;
    @Schema(description = "科目") private String subject;
    @Schema(description = "年级") private String grade;
    @Schema(description = "题型") private String questionType;
    @Schema(description = "知识点") private String knowledgePoint;
    @Schema(description = "错误原因") private String wrongReason;
    @Schema(description = "正确答案") private String correctAnswer;
    @Schema(description = "解析") private String analysis;
    @Schema(description = "来源") private String source;
    @Schema(description = "错题图片") private String imageUrls;
    @Schema(description = "状态 1正常 2已归档") private Integer status;
    @Schema(description = "录入来源") private String ocrSource;
    @Schema(description = "重练次数(按学生筛选时)") private Integer retryCount;
    @Schema(description = "最近重练时间(按学生筛选时)") private LocalDateTime lastRetryTime;
    @Schema(description = "订正状态(按学生筛选时) 1待订正 2已提交 3已通过 4再订正") private Integer correctStatus;
    @Schema(description = "订正状态文案") private String correctStatusText;
    @Schema(description = "订正图片(按学生筛选时)") private String correctImageUrls;
    @Schema(description = "订正提交时间") private LocalDateTime submitTime;
    @Schema(description = "批改评语") private String reviewComment;
    @Schema(description = "批改时间") private LocalDateTime reviewTime;
    @Schema(description = "已通过人数") private Integer passedCount;
    @Schema(description = "已提交待核销人数") private Integer submittedCount;
    @Schema(description = "关联学生是否全部已通过") private Boolean allStudentsPassed;
    @Schema(description = "关联学生") private List<StudentBriefVo> students;
    @Schema(description = "动态字段值") private Map<String, String> fieldValues;
    @Schema(description = "创建时间") private LocalDateTime createTime;
}
