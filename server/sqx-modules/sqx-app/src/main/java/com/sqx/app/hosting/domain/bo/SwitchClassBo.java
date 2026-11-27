package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 教师切换当前班级。
 */
@Data
public class SwitchClassBo {
    @NotNull
    @Schema(description = "班级ID")
    private Long classId;
}
