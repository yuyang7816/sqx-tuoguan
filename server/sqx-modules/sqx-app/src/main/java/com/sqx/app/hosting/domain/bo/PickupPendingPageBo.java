package com.sqx.app.hosting.domain.bo;

import com.sqx.common.mybatis.domain.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师端待接送分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PickupPendingPageBo extends PageParam {

    @Schema(description = "班级ID，不传则查询教师负责的全部班级")
    private Long classId;

    @Schema(description = "学生姓名关键词")
    private String keyword;
}
