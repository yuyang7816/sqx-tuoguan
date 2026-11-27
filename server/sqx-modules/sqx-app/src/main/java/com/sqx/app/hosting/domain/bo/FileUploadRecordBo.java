package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotBlank;



/**
 * 业务类型
 */
@Data
public class FileUploadRecordBo {
    @NotBlank @Schema(description = "业务类型") private String bizType;
    @NotBlank @Schema(description = "文件名") private String fileName;
    @NotBlank @Schema(description = "文件URL") private String fileUrl;
    @Schema(description = "文件类型") private String fileType;
    @Schema(description = "文件大小") private Long fileSize;
}
