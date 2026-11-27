package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 通知公告分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NoticePageBo extends PageParam {
    @Schema(description = "角色类型 1家长 2教师") private Integer roleType;
    @Schema(description = "通知类型 1普通公告 2需家长回执") private Integer noticeType;
}
