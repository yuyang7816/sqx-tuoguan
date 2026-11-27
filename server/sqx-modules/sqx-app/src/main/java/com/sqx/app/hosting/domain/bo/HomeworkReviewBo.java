package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import javax.validation.constraints.NotNull;



/**
 * 提交ID
 */
@Data
public class HomeworkReviewBo {
    @NotNull @Schema(description = "提交ID") private Long submissionId;
    @Schema(description = "星级评分1-5") private Integer starScore;
    @Schema(description = "文字点评") private String comment;
    @Schema(description = "错题图片") private String wrongImageUrls;
    @Schema(description = "语音点评URL") private String voiceUrl;
}
