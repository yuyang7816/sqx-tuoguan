package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 作业ID
 */
@Data
public class HomeworkInfoBo {
    @NotNull @Schema(description = "作业ID") private Long homeworkId;
    @Schema(description = "学生ID") private Long studentId;
}
