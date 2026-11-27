package com.sqx.app.hosting.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 错题本导出结果。
 */
@Data
public class ErrorBookExportVo {

    @Schema(description = "文件访问地址")
    private String fileUrl;

    @Schema(description = "文件名")
    private String fileName;

    @Schema(description = "在线打印地址，与 fileUrl 相同")
    private String printUrl;

    @Schema(description = "HTML 原文，前端可直接预览/打印，不依赖外链是否可访问")
    private String htmlContent;
}
