package com.sqx.app.hosting.domain.bo;

import com.sqx.app.hosting.domain.vo.SameQuestionVo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 教师端：错题练习卷发给家长。
 */
@Data
public class WrongQuestionSharePrintBo {

    @NotNull(message = "错题ID不能为空")
    @Schema(description = "错题ID")
    private Long wrongQuestionId;

    @NotBlank(message = "导出类型不能为空")
    @Schema(description = "导出类型：retry=重练本，same=同款考题")
    private String exportType;

    @Schema(description = "指定学员；空则发给该错题全部关联学员的家长")
    private List<Long> studentIds;

    @Schema(description = "指定家长用户ID；空则发给范围内全部已绑定家长")
    private List<Long> parentUserIds;

    @Schema(description = "精确接收人（学员+家长）；有值时优先按此项发送")
    private List<WrongQuestionShareRecipientBo> recipients;

    @Schema(description = "同款考题条数")
    private Integer limit;

    @Schema(description = "已生成的同款考题")
    private List<SameQuestionVo> sameQuestions;
}
