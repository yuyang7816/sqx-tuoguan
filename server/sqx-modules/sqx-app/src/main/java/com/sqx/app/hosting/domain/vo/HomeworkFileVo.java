package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * 文件类型
 */
@Data
public class HomeworkFileVo {
    @Schema(description = "文件类型") private Integer fileType;
    @Schema(description = "文件URL") private String fileUrl;
}
