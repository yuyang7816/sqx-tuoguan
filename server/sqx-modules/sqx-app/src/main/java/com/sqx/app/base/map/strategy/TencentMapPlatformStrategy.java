package com.sqx.app.base.map.strategy;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sqx.app.base.map.domain.vo.AddressVo;
import com.sqx.app.base.map.domain.vo.MapPoiVo;
import com.sqx.app.base.utils.SysConfigUtil;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.http.OkHttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 腾讯地图 WebService
 *
 * @author chengming
 * @since 2025/8/11
 */
@Slf4j
public class TencentMapPlatformStrategy implements IMapPlatformStrategy {

    private static final String GEOCODER_API = "https://apis.map.qq.com/ws/geocoder/v1/";
    private static final String SUGGESTION_API = "https://apis.map.qq.com/ws/place/v1/suggestion";
    private static final String SEARCH_API = "https://apis.map.qq.com/ws/place/v1/search";
    private static final String IP_API = "https://apis.map.qq.com/ws/location/v1/ip";

    @Override
    public AddressVo reverseGeocode(String lat, String lng) {
        if (StringUtils.isBlank(lat) || StringUtils.isBlank(lng)) {
            throw new IllegalArgumentException("经纬度不能为空");
        }

        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("location", lat + "," + lng);
        paramMap.put("key", requireKey());
        paramMap.put("get_poi", "1");

        JSONObject result = requestResult(GEOCODER_API, paramMap);
        return toAddressVo(result, lat, lng);
    }

    @Override
    public AddressVo geocode(String address) {
        if (StringUtils.isBlank(address)) {
            throw new IllegalArgumentException("地址不能为空");
        }

        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("address", address.trim());
        paramMap.put("key", requireKey());

        JSONObject result = requestResult(GEOCODER_API, paramMap);
        JSONObject location = result.getJSONObject("location");
        String lat = location == null ? null : location.getString("lat");
        String lng = location == null ? null : location.getString("lng");
        AddressVo vo = toAddressVo(result, lat, lng);
        if (StringUtils.isBlank(vo.getAddress())) {
            vo.setAddress(address.trim());
        }
        return vo;
    }

    @Override
    public List<MapPoiVo> search(String keyword, String lat, String lng, String region) {
        if (StringUtils.isBlank(keyword)) {
            throw new IllegalArgumentException("搜索关键词不能为空");
        }

        String key = requireKey();
        List<MapPoiVo> suggestionList = searchBySuggestion(keyword.trim(), lat, lng, region, key);
        if (!suggestionList.isEmpty()) {
            return suggestionList;
        }
        return searchByPlace(keyword.trim(), lat, lng, region, key);
    }

    @Override
    public AddressVo ipLocation(String ip) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("key", requireKey());
        // 必须传客户端 IP，否则腾讯会按后端服务器出口 IP 定位
        if (StringUtils.isNotBlank(ip) && !"unknown".equalsIgnoreCase(ip)
                && !ip.startsWith("127.") && !ip.startsWith("192.168.")
                && !ip.startsWith("10.") && !ip.startsWith("172.")) {
            paramMap.put("ip", ip.trim());
        }

        JSONObject result = requestResult(IP_API, paramMap);
        JSONObject location = result.getJSONObject("location");
        if (location == null) {
            throw new BizException("腾讯地图 IP 定位失败：无坐标");
        }
        String lat = location.getString("lat");
        String lng = location.getString("lng");

        JSONObject adInfo = result.getJSONObject("ad_info");
        AddressVo vo = new AddressVo();
        vo.setLat(lat);
        vo.setLng(lng);
        if (adInfo != null) {
            vo.setCountry(adInfo.getString("nation"));
            vo.setProvince(adInfo.getString("province"));
            vo.setCity(adInfo.getString("city"));
            vo.setDistrict(adInfo.getString("district"));
            vo.setAddress(joinAddress(
                    adInfo.getString("province"),
                    adInfo.getString("city"),
                    adInfo.getString("district")
            ));
        }
        if (StringUtils.isBlank(vo.getAddress())) {
            vo.setAddress(joinAddress(vo.getProvince(), vo.getCity(), vo.getDistrict()));
        }
        return vo;
    }

    private List<MapPoiVo> searchBySuggestion(String keyword, String lat, String lng, String region, String key) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("keyword", keyword);
        paramMap.put("key", key);
        paramMap.put("page_size", "10");
        paramMap.put("policy", "1");
        if (StringUtils.isNotBlank(region)) {
            paramMap.put("region", region.trim());
            paramMap.put("region_fix", "0");
        }
        if (StringUtils.isNotBlank(lat) && StringUtils.isNotBlank(lng)) {
            paramMap.put("location", lat + "," + lng);
        }

        try {
            JSONObject respJson = requestJson(SUGGESTION_API, paramMap);
            JSONArray data = respJson.getJSONArray("data");
            return parsePoiArray(data);
        } catch (Exception ex) {
            log.warn("腾讯地图 suggestion 搜索失败: {}", ex.getMessage());
            return new ArrayList<>();
        }
    }

    private List<MapPoiVo> searchByPlace(String keyword, String lat, String lng, String region, String key) {
        Map<String, String> paramMap = new HashMap<>();
        paramMap.put("keyword", keyword);
        paramMap.put("key", key);
        paramMap.put("page_size", "10");
        if (StringUtils.isNotBlank(lat) && StringUtils.isNotBlank(lng)) {
            paramMap.put("boundary", "nearby(" + lat + "," + lng + ",50000)");
        } else if (StringUtils.isNotBlank(region)) {
            paramMap.put("boundary", "region(" + region.trim() + ",0)");
        } else {
            // 无城市时按关键词本身作为区域兜底（如「西安」）
            paramMap.put("boundary", "region(" + keyword + ",0)");
        }

        JSONObject respJson = requestJson(SEARCH_API, paramMap);
        return parsePoiArray(respJson.getJSONArray("data"));
    }

    private List<MapPoiVo> parsePoiArray(JSONArray data) {
        List<MapPoiVo> list = new ArrayList<>();
        if (data == null || data.isEmpty()) {
            return list;
        }
        for (int i = 0; i < data.size(); i++) {
            JSONObject item = data.getJSONObject(i);
            if (item == null) {
                continue;
            }
            JSONObject location = item.getJSONObject("location");
            if (location == null) {
                continue;
            }
            String lat = location.getString("lat");
            String lng = location.getString("lng");
            if (StringUtils.isBlank(lat) || StringUtils.isBlank(lng)) {
                continue;
            }
            String name = StringUtils.defaultIfBlank(item.getString("title"), item.getString("name"));
            String address = StringUtils.defaultIfBlank(item.getString("address"), name);
            if (StringUtils.isNotBlank(name) && StringUtils.isNotBlank(address) && !address.contains(name)) {
                address = address + " " + name;
            }
            MapPoiVo poi = new MapPoiVo();
            poi.setName(StringUtils.defaultIfBlank(name, address));
            poi.setAddress(StringUtils.defaultIfBlank(address, name));
            poi.setLat(lat);
            poi.setLng(lng);
            list.add(poi);
        }
        return list;
    }

    private AddressVo toAddressVo(JSONObject result, String lat, String lng) {
        AddressVo vo = new AddressVo();
        vo.setLat(lat);
        vo.setLng(lng);

        if (result == null) {
            return vo;
        }

        JSONObject location = result.getJSONObject("location");
        if (location != null) {
            if (StringUtils.isBlank(vo.getLat())) {
                vo.setLat(location.getString("lat"));
            }
            if (StringUtils.isBlank(vo.getLng())) {
                vo.setLng(location.getString("lng"));
            }
        }

        JSONObject addressComponent = result.getJSONObject("address_component");
        if (addressComponent != null) {
            vo.setCountry(addressComponent.getString("nation"));
            vo.setProvince(addressComponent.getString("province"));
            vo.setCity(addressComponent.getString("city"));
            vo.setDistrict(addressComponent.getString("district"));
            vo.setTown(addressComponent.getString("street"));
            vo.setRoad(addressComponent.getString("street_number"));
        }

        String address = result.getString("address");
        JSONObject formatted = result.getJSONObject("formatted_addresses");
        if (formatted != null) {
            String recommend = formatted.getString("recommend");
            if (StringUtils.isNotBlank(recommend)) {
                address = recommend;
            }
        }
        if (StringUtils.isBlank(address)) {
            address = joinAddress(vo.getProvince(), vo.getCity(), vo.getDistrict(), vo.getTown(), vo.getRoad());
        }
        vo.setAddress(address);
        return vo;
    }

    private JSONObject requestResult(String api, Map<String, String> paramMap) {
        JSONObject respJson = requestJson(api, paramMap);
        JSONObject result = respJson.getJSONObject("result");
        if (result == null) {
            throw new BizException("腾讯地图返回为空");
        }
        return result;
    }

    private JSONObject requestJson(String api, Map<String, String> paramMap) {
        String resp;
        try {
            resp = OkHttpUtil.doGet(api, paramMap);
            if (StringUtils.isBlank(resp)) {
                throw new BizException("请求腾讯地图失败: empty response");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("请求腾讯地图失败: " + e.getMessage(), e);
        }

        JSONObject respJson = JSON.parseObject(resp);
        Integer status = respJson.getInteger("status");
        if (!Objects.equals(0, status)) {
            throw new BizException("腾讯地图错误: " + StringUtils.defaultIfBlank(respJson.getString("message"), "unknown"));
        }
        return respJson;
    }

    private String requireKey() {
        String key = SysConfigUtil.getConfigValue("map_tencent_key");
        if (StringUtils.isBlank(key)) {
            throw new BizException("未配置腾讯地图 key（map_tencent_key）");
        }
        return key;
    }

    private String joinAddress(String... parts) {
        StringBuilder sb = new StringBuilder();
        if (parts == null) {
            return "";
        }
        for (String part : parts) {
            if (StringUtils.isNotBlank(part)) {
                sb.append(part.trim());
            }
        }
        return sb.toString();
    }
}
