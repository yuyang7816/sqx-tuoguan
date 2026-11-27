package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 按首字母分组的学员列表。
 */
@Data
public class StudentLetterGroupVo {
    @Schema(description = "首字母（大写 A-Z，无法识别时为 #）")
    private String letter;

    @Schema(description = "该分组学员")
    private List<StudentBriefVo> students;
}
