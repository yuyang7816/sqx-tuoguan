package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.admin.domain.bo.AdminCampusSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminCampusScopeBo;
import com.sqx.app.hosting.admin.service.AdminHostingScopeService;
import com.sqx.app.hosting.admin.utils.AdminHostingPermissionHelper;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.IHostingAdminCampusService;
import com.sqx.app.hosting.db.service.IOrgCampusService;
import com.sqx.app.hosting.domain.entity.HostingAdminCampus;
import com.sqx.app.hosting.domain.entity.OrgCampus;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理端校区与运营权限服务实现。
 */
@Service
public class AdminHostingScopeServiceImpl implements AdminHostingScopeService {

    @Resource
    private IOrgCampusService orgCampusService;
    @Resource
    private IHostingAdminCampusService hostingAdminCampusService;
    @Resource
    private AdminHostingPermissionHelper adminHostingPermissionHelper;

    @Override
    public List<Map<String, Object>> listCampus(Long institutionId) {
        LambdaQueryWrapper<OrgCampus> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(institutionId != null, OrgCampus::getInstitutionId, institutionId)
                .orderByAsc(OrgCampus::getId);
        List<OrgCampus> campuses = orgCampusService.list(wrapper);
        List<Long> managed = adminHostingPermissionHelper.getManagedCampusIds();
        return campuses.stream()
                .filter(c -> adminHostingPermissionHelper.isSuperAdmin()
                        || CollectionUtils.isEmpty(managed)
                        || managed.contains(c.getId()))
                .map(this::toCampusRow)
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> getCampusScope(Long sysUserId) {
        return hostingAdminCampusService.list(new LambdaQueryWrapper<HostingAdminCampus>()
                        .eq(HostingAdminCampus::getSysUserId, sysUserId))
                .stream().map(HostingAdminCampus::getCampusId).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveCampusScope(AdminCampusScopeBo bo) {
        if (!adminHostingPermissionHelper.isSuperAdmin()) {
            throw new com.sqx.common.core.exception.BizException("仅总管理员可配置运营权限");
        }
        hostingAdminCampusService.remove(new LambdaQueryWrapper<HostingAdminCampus>()
                .eq(HostingAdminCampus::getSysUserId, bo.getSysUserId()));
        if (CollectionUtils.isEmpty(bo.getCampusIds())) {
            return;
        }
        List<HostingAdminCampus> rows = new ArrayList<>();
        for (Long campusId : bo.getCampusIds()) {
            HostingAdminCampus row = new HostingAdminCampus();
            row.setSysUserId(bo.getSysUserId());
            row.setCampusId(campusId);
            rows.add(row);
        }
        hostingAdminCampusService.saveBatch(rows);
    }

    @Override
    public void saveCampus(AdminCampusSaveBo bo) {
        adminHostingPermissionHelper.validateCampusAccess(null);
        OrgCampus campus = new OrgCampus();
        campus.setInstitutionId(bo.getInstitutionId());
        campus.setName(bo.getName());
        campus.setAddress(bo.getAddress());
        campus.setStatus(bo.getStatus() == null ? HostingConstant.STATUS_NORMAL : bo.getStatus());
        orgCampusService.save(campus);
    }

    @Override
    public void updateCampus(AdminCampusSaveBo bo) {
        if (bo.getId() == null) {
            throw new com.sqx.common.core.exception.BizException("校区ID不能为空");
        }
        OrgCampus campus = orgCampusService.getById(bo.getId());
        if (campus == null) {
            throw new com.sqx.common.core.exception.BizException("校区不存在");
        }
        adminHostingPermissionHelper.validateCampusAccess(campus.getId());
        if (bo.getInstitutionId() != null) {
            campus.setInstitutionId(bo.getInstitutionId());
        }
        if (bo.getName() != null) {
            campus.setName(bo.getName());
        }
        if (bo.getAddress() != null) {
            campus.setAddress(bo.getAddress());
        }
        if (bo.getStatus() != null) {
            campus.setStatus(bo.getStatus());
        }
        orgCampusService.updateById(campus);
    }

    @Override
    public void deleteCampus(Long id) {
        OrgCampus campus = orgCampusService.getById(id);
        if (campus == null) {
            return;
        }
        adminHostingPermissionHelper.validateCampusAccess(campus.getId());
        orgCampusService.removeById(id);
    }

    private Map<String, Object> toCampusRow(OrgCampus campus) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", campus.getId());
        row.put("campusId", campus.getId());
        row.put("name", campus.getName());
        row.put("campusName", campus.getName());
        row.put("address", campus.getAddress());
        row.put("institutionId", campus.getInstitutionId());
        row.put("status", campus.getStatus());
        return row;
    }
}
