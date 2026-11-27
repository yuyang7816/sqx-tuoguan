package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;



/**
 * 文件类型 1图片2视频3音频4文件
 */
@Data
public class HomeworkFileBo {
    @Schema(description = "文件类型 1图片2视频3音频4文件") private Integer fileType;
    @Schema(description = "文件URL") private String fileUrl;
}
