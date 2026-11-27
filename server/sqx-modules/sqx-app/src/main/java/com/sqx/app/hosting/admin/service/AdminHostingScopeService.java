package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.bo.AdminCampusSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminCampusScopeBo;

import java.util.List;
import java.util.Map;

/**
 * 管理端校区与运营权限服务。
 */
public interface AdminHostingScopeService {

    List<Map<String, Object>> listCampus(Long institutionId);

    List<Long> getCampusScope(Long sysUserId);

    void saveCampusScope(AdminCampusScopeBo bo);

    void saveCampus(AdminCampusSaveBo bo);

    void updateCampus(AdminCampusSaveBo bo);

    void deleteCampus(Long id);
}
