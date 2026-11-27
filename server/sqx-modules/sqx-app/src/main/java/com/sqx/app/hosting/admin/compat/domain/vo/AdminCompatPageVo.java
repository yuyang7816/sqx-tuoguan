package com.sqx.app.hosting.admin.compat.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;



/**
 * 管理端兼容分页结果
 */
@Getter
@Setter
@Schema(name = "AdminCompatPageVo", description = "管理端兼容分页结果")
public class AdminCompatPageVo {

    @Schema(description = "数据列表")
    private List<Map<String, Object>> list;

    @Schema(description = "数据列表(legacy)")
    private List<Map<String, Object>> records;

    @Schema(description = "总条数")
    private long total;

    @Schema(description = "总条数(legacy)")
    private long totalCount;

    /**
     * 设置总条数并同步 legacy 字段。
     */
    public void setTotal(long total) {
        this.total = total;
        this.totalCount = total;
    }

    /**
     * 设置列表并同步 legacy records 字段。
     */
    public void setList(List<Map<String, Object>> list) {
        this.list = list;
        this.records = list;
    }
}
