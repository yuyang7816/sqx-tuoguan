package com.sqx.app.base.map.service;

import com.sqx.app.base.map.domain.vo.AddressVo;
import com.sqx.app.base.map.domain.vo.MapPoiVo;

import java.util.List;

/**
 * @author chengming
 * @since 2025/7/22
 */
public interface MapService {

    AddressVo reverseGeocode(String lat, String lng);

    AddressVo geocode(String address);

    List<MapPoiVo> search(String keyword, String lat, String lng, String region);

    AddressVo ipLocation(String ip);
}
