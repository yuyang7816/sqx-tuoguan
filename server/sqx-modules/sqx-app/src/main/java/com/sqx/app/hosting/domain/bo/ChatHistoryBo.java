package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import javax.validation.constraints.NotNull;



/**
 * 会话ID
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChatHistoryBo extends PageParam {
    @NotNull @Schema(description = "会话ID") private Long sessionId;
}
