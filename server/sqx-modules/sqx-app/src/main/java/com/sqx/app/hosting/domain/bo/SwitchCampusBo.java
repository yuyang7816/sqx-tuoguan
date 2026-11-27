package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 教师切换当前校区。
 */
@Data
public class SwitchCampusBo {
    @NotNull
    @Schema(description = "校区ID")
    private Long campusId;
}
