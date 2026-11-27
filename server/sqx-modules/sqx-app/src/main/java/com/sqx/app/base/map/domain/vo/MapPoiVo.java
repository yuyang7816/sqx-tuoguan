package com.sqx.app.base.map.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 地图地点搜索结果
 */
@Data
public class MapPoiVo {

    @Schema(description = "地点名称")
    private String name;

    @Schema(description = "详细地址")
    private String address;

    @Schema(description = "纬度")
    private String lat;

    @Schema(description = "经度")
    private String lng;
}
