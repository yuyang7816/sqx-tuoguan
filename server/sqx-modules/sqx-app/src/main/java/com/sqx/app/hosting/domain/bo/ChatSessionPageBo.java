package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;

/**
 * 聊天会话分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChatSessionPageBo extends PageParam {

    @NotNull
    @Schema(description = "角色类型：1家长 2教师")
    private Integer roleType;

    @Schema(description = "关键词，匹配学员/对方姓名")
    private String keyword;
}
