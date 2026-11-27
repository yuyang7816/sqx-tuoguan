package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * 文件ID
 */
@Data
public class FileResourceVo {
    @Schema(description = "文件ID") private Long id;
    @Schema(description = "文件名") private String fileName;
    @Schema(description = "文件URL") private String fileUrl;
    @Schema(description = "文件类型") private String fileType;
}
