package com.sqx.app.base.map.strategy;

import com.sqx.app.base.map.domain.vo.AddressVo;
import com.sqx.app.base.map.domain.vo.MapPoiVo;
import com.sqx.common.core.exception.BizException;

import java.util.List;

/**
 * @author chengming
 * @since 2025/8/11
 */
public interface IMapPlatformStrategy {

    /**
     * 反向地理编码（根据经纬度获取地址信息）
     */
    AddressVo reverseGeocode(String lat, String lng);

    /**
     * 正向地理编码（根据地址获取经纬度）
     */
    default AddressVo geocode(String address) {
        throw new BizException("当前地图平台暂不支持地址解析");
    }

    /**
     * 地点搜索
     *
     * @param keyword 关键词
     * @param lat     可选，附近中心纬度
     * @param lng     可选，附近中心经度
     * @param region  可选，城市名
     */
    default List<MapPoiVo> search(String keyword, String lat, String lng, String region) {
        throw new BizException("当前地图平台暂不支持地点搜索");
    }

    /**
     * 根据 IP 定位（城市级）；ip 为空时由地图服务商按请求出口 IP 解析
     */
    default AddressVo ipLocation(String ip) {
        throw new BizException("当前地图平台暂不支持 IP 定位");
    }
}
