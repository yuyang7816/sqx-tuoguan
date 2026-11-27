package com.sqx.app.hosting.admin.compat.service;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;

import java.util.Map;

/**
 * 管理端内容运营兼容服务（城市、App 升级配置）。
 */
public interface AdminContentCompatService {

    AdminCompatPageVo selectCityList(Long page, Long limit, String city);

    void insertCity(Map<String, Object> data);

    void updateCity(Map<String, Object> data);

    void deleteCity(Long cityId);

    AdminCompatPageVo selectAppInfoList(Long page, Long limit);

    void saveAppInfo(Map<String, Object> data);

    void deleteAppInfo(Long id);
}
