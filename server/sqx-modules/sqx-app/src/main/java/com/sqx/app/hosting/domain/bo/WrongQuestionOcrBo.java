package com.sqx.app.hosting.domain.bo;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.sqx.app.hosting.utils.FlexibleUrlDeserializer;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class WrongQuestionOcrBo {
    @NotBlank
    @Schema(description = "错题图片URL")
    @JsonDeserialize(using = FlexibleUrlDeserializer.class)
    private String imageUrl;
}
