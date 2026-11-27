package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class WrongQuestionArchiveBo {
    @NotNull
    @Schema(description = "错题ID")
    private Long id;

    @NotNull
    @Schema(description = "状态：1正常 2已归档")
    private Integer status;
}
