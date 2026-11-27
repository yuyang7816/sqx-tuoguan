package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WrongQuestionRetryVo {
    @Schema(description = "累计重练次数") private Integer retryCount;
    @Schema(description = "最近重练时间") private LocalDateTime lastRetryTime;
}
