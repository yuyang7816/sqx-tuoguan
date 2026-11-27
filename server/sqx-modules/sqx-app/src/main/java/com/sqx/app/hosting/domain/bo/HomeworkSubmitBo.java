package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;
import java.util.List;



/**
 * 作业ID
 */
@Data
public class HomeworkSubmitBo {
    @NotNull @Schema(description = "作业ID") private Long homeworkId;
    @NotNull @Schema(description = "学生ID") private Long studentId;
    @Schema(description = "文本内容") private String content;
    @Schema(description = "附件列表") private List<HomeworkFileBo> files;
}
