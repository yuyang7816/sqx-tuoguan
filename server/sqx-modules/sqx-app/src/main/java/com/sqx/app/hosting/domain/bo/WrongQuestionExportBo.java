package com.sqx.app.hosting.domain.bo;

import com.sqx.app.hosting.domain.vo.SameQuestionVo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 错题本导出参数。
 */
@Data
public class WrongQuestionExportBo {

    @NotNull(message = "错题ID不能为空")
    @Schema(description = "错题ID")
    private Long wrongQuestionId;

    @NotBlank(message = "导出类型不能为空")
    @Schema(description = "导出类型：retry=重练本，same=同款考题")
    private String exportType;

    @Schema(description = "同款考题条数，exportType=same 且未传 sameQuestions 时有效，默认3")
    private Integer limit;

    @Schema(description = "已生成的同款考题，传了则导出不再调用 AI，避免重复耗时")
    private List<SameQuestionVo> sameQuestions;

    @Schema(description = "家长端导出时必填，用于鉴权")
    private Long studentId;
}
