package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 组织架构下拉查询。
 */
@Data
public class OrgQueryBo {
    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "机构ID（同学校ID）")
    private Long institutionId;

    @Schema(description = "年级ID")
    private Long gradeId;

    public Long resolveSchoolId() {
        return institutionId != null ? institutionId : schoolId;
    }
}
