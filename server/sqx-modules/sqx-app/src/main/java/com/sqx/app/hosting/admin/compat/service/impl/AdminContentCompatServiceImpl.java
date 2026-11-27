package com.sqx.app.hosting.admin.compat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminContentCompatService;
import com.sqx.app.hosting.admin.utils.AdminHostingConvertHelper;
import com.sqx.app.hosting.db.service.IAdminAppInfoService;
import com.sqx.app.hosting.db.service.IAdminCityService;
import com.sqx.app.hosting.domain.entity.AdminAppInfo;
import com.sqx.app.hosting.domain.entity.AdminCity;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminContentCompatServiceImpl implements AdminContentCompatService {

    @Resource
    private IAdminCityService adminCityService;
    @Resource
    private IAdminAppInfoService adminAppInfoService;

    @Override
    public AdminCompatPageVo selectCityList(Long page, Long limit, String city) {
        LambdaQueryWrapper<AdminCity> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(city), AdminCity::getCityName, city);
        wrapper.orderByDesc(AdminCity::getId);
        IPage<AdminCity> pageResult = adminCityService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AdminCity item : pageResult.getRecords()) {
            rows.add(toCityRow(item));
        }
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void insertCity(Map<String, Object> data) {
        String cityName = getString(data, "city");
        if (StringUtils.isBlank(cityName)) {
            throw new BizException("城市名称不能为空");
        }
        AdminCity city = new AdminCity();
        city.setCityName(cityName.trim());
        city.setStatus(toInteger(data.get("status")) == null ? 1 : toInteger(data.get("status")));
        adminCityService.save(city);
    }

    @Override
    public void updateCity(Map<String, Object> data) {
        Long cityId = toLong(data.get("cityId"));
        if (cityId == null) {
            cityId = toLong(data.get("id"));
        }
        if (cityId == null) {
            throw new BizException("cityId不能为空");
        }
        AdminCity city = adminCityService.getById(cityId);
        if (city == null) {
            throw new BizException("城市不存在");
        }
        if (data.containsKey("city")) {
            String cityName = getString(data, "city");
            if (StringUtils.isBlank(cityName)) {
                throw new BizException("城市名称不能为空");
            }
            city.setCityName(cityName.trim());
        }
        if (data.containsKey("status")) {
            city.setStatus(toInteger(data.get("status")));
        }
        adminCityService.updateById(city);
    }

    @Override
    public void deleteCity(Long cityId) {
        if (cityId == null) {
            throw new BizException("cityId不能为空");
        }
        adminCityService.removeById(cityId);
    }

    @Override
    public AdminCompatPageVo selectAppInfoList(Long page, Long limit) {
        LambdaQueryWrapper<AdminAppInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(AdminAppInfo::getId);
        IPage<AdminAppInfo> pageResult = adminAppInfoService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AdminAppInfo item : pageResult.getRecords()) {
            rows.add(toAppInfoRow(item));
        }
        return toPageVo(rows, pageResult.getTotal());
    }

    @Override
    public void saveAppInfo(Map<String, Object> data) {
        Long id = toLong(data.get("id"));
        AdminAppInfo entity = id == null ? new AdminAppInfo() : adminAppInfoService.getById(id);
        if (id != null && entity == null) {
            throw new BizException("升级配置不存在");
        }
        entity.setWgtUrl(requireText(data, "wgtUrl"));
        entity.setAndroidWgtUrl(requireText(data, "androidWgtUrl"));
        entity.setIosWgtUrl(requireText(data, "iosWgtUrl"));
        entity.setVersion(requireText(data, "version"));
        entity.setIosVersion(requireText(data, "iosVersion"));
        entity.setMethod(requireText(data, "method"));
        entity.setDes(requireText(data, "des"));
        if (id == null) {
            adminAppInfoService.save(entity);
        } else {
            adminAppInfoService.updateById(entity);
        }
    }

    @Override
    public void deleteAppInfo(Long id) {
        if (id == null) {
            throw new BizException("id不能为空");
        }
        adminAppInfoService.removeById(id);
    }

    private Map<String, Object> toCityRow(AdminCity item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("cityId", item.getId());
        row.put("id", item.getId());
        row.put("city", item.getCityName());
        row.put("cityName", item.getCityName());
        row.put("status", item.getStatus());
        row.put("createTime", AdminHostingConvertHelper.formatDateTime(item.getCreateTime()));
        return row;
    }

    private Map<String, Object> toAppInfoRow(AdminAppInfo item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", item.getId());
        row.put("wgtUrl", item.getWgtUrl());
        row.put("androidWgtUrl", item.getAndroidWgtUrl());
        row.put("iosWgtUrl", item.getIosWgtUrl());
        row.put("version", item.getVersion());
        row.put("iosVersion", item.getIosVersion());
        row.put("method", item.getMethod());
        row.put("des", item.getDes());
        row.put("createAt", AdminHostingConvertHelper.formatDateTime(item.getCreateTime()));
        row.put("createTime", AdminHostingConvertHelper.formatDateTime(item.getCreateTime()));
        return row;
    }

    private AdminCompatPageVo toPageVo(List<Map<String, Object>> rows, long total) {
        AdminCompatPageVo vo = new AdminCompatPageVo();
        vo.setList(rows);
        vo.setRecords(rows);
        vo.setTotal(total);
        vo.setTotalCount(total);
        return vo;
    }

    private String requireText(Map<String, Object> data, String key) {
        String value = getString(data, key);
        if (StringUtils.isBlank(value)) {
            throw new BizException(key + "不能为空");
        }
        return value.trim();
    }

    private String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Long toLong(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private Integer toInteger(Object value) {
        if (value == null || StringUtils.isBlank(String.valueOf(value))) {
            return null;
        }
        return Integer.valueOf(String.valueOf(value));
    }
}
