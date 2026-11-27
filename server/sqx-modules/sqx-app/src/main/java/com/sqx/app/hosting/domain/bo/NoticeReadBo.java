package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 通知已读/回执。
 */
@Data
public class NoticeReadBo {
    @NotNull @Schema(description = "通知ID") private Long noticeId;
    @Schema(description = "角色类型 1家长 2教师") private Integer roleType;
}
