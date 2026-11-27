package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class WrongQuestionOcrVo {
    @Schema(description = "识别题干") private String title;
    @Schema(description = "原始全文") private String rawText;
    @Schema(description = "图片地址") private String imageUrl;
    @Schema(description = "按行文本") private List<String> lines;
}
