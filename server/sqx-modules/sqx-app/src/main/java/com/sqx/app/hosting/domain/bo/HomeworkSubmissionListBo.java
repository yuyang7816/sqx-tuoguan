package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 作业提交列表查询
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class HomeworkSubmissionListBo extends PageParam {
    @NotNull
    @Schema(description = "作业ID")
    private Long homeworkId;

    @Schema(description = "批改筛选：1待批改 2已批改，空为全部")
    private Integer reviewStatus;
}
