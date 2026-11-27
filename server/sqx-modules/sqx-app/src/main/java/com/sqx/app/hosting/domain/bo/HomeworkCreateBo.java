package com.sqx.app.hosting.domain.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;


/**
 * 班级ID
 */
@Data
public class HomeworkCreateBo {
    @NotNull
    @Schema(description = "班级ID")
    private Long classId;
    @NotBlank
    @Schema(description = "科目")
    private String subject;
    @NotBlank
    @Schema(description = "作业标题")
    private String title;
    @Schema(description = "作业说明")
    private String description;
    @Schema(description = "附件URL")
    private String attachmentUrls;
    @Schema(description = "截止时间，草稿可不传")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;
    @Schema(description = "允许补交 0否1是")
    private Integer allowLateSubmit;
    @Schema(description = "指定学生ID列表，空则全班")
    private List<Long> studentIds;

    @Schema(description = "是否保存为草稿")
    private Boolean saveDraft;
}
