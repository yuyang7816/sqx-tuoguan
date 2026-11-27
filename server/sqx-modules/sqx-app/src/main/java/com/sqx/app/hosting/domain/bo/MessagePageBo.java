package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;



/**
 * 消息类型
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MessagePageBo extends PageParam {
    @Schema(description = "消息类型") private String msgType;
    @Schema(description = "是否已读 0未读1已读") private Integer isRead;
}
