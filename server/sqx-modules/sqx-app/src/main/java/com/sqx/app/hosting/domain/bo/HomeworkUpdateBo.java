package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 教师编辑作业。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HomeworkUpdateBo extends HomeworkCreateBo {
    @NotNull @Schema(description = "作业ID") private Long homeworkId;
}
