package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 学生ID
 */
@Data
public class StudentInfoBo {
    @NotNull(message = "学生ID不能为空")
    @Schema(description = "学生ID")
    private Long studentId;
}
