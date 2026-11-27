package com.sqx.app.base.map.controller;

import com.sqx.app.base.map.domain.vo.AddressVo;
import com.sqx.app.base.map.domain.vo.MapPoiVo;
import com.sqx.app.base.map.service.MapService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author chengming
 * @since 2025/7/22
 */
@Tag(name = "地图")
@RestController
@RequestMapping("app/map")
public class MapController {

    @Resource
    private MapService mapService;

    @Operation(summary = "反向地理编码（根据经纬度获取地址信息）")
    @GetMapping("reverseGeocode")
    public Result<AddressVo> reverseGeocode(@RequestParam String lat, @RequestParam String lng) {
        return Result.success(mapService.reverseGeocode(lat, lng));
    }

    @Operation(summary = "正向地理编码（根据地址获取经纬度）")
    @GetMapping("geocode")
    public Result<AddressVo> geocode(@RequestParam String address) {
        return Result.success(mapService.geocode(address));
    }

    @Operation(summary = "地点搜索")
    @GetMapping("search")
    public Result<List<MapPoiVo>> search(
            @RequestParam String keyword,
            @RequestParam(required = false) String lat,
            @RequestParam(required = false) String lng,
            @RequestParam(required = false) String region
    ) {
        return Result.success(mapService.search(keyword, lat, lng, region));
    }

    @Operation(summary = "IP 定位（城市级，用于浏览器无法定位时的兜底）")
    @GetMapping("ipLocation")
    public Result<AddressVo> ipLocation(HttpServletRequest request) {
        return Result.success(mapService.ipLocation(resolveClientIp(request)));
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ip = request.getHeader("x-forwarded-for");
        if (StringUtils.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (StringUtils.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (StringUtils.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (StringUtils.isNotBlank(ip) && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
