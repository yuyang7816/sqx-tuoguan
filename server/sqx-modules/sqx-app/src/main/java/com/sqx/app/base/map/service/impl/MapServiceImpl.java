package com.sqx.app.base.map.service.impl;

import com.sqx.app.base.map.domain.vo.AddressVo;
import com.sqx.app.base.map.domain.vo.MapPoiVo;
import com.sqx.app.base.map.factory.MapFactory;
import com.sqx.app.base.map.service.MapService;
import com.sqx.app.base.map.strategy.IMapPlatformStrategy;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.redis.utils.ConfigUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author chengming
 * @since 2025/7/22
 */
@Slf4j
@Service
public class MapServiceImpl implements MapService {

    @Override
    public AddressVo reverseGeocode(String lat, String lng) {
        return currentPlatform().reverseGeocode(lat, lng);
    }

    @Override
    public AddressVo geocode(String address) {
        return currentPlatform().geocode(address);
    }

    @Override
    public List<MapPoiVo> search(String keyword, String lat, String lng, String region) {
        return currentPlatform().search(keyword, lat, lng, region);
    }

    @Override
    public AddressVo ipLocation(String ip) {
        return currentPlatform().ipLocation(ip);
    }

    private IMapPlatformStrategy currentPlatform() {
        String mapPlatform = ConfigUtil.getConfigValue("map_platform");
        if (StringUtils.isBlank(mapPlatform)) {
            throw new BizException("未配置地图平台 map_platform（1腾讯/2天地图/3谷歌）");
        }
        // MapFactory 已兼容数字码与字符串码
        return MapFactory.getInstance().getPlatform(mapPlatform);
    }
}
