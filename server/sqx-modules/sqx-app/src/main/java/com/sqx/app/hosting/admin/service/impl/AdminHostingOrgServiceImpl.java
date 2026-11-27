package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminPageBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingOrgService;
import com.sqx.app.hosting.admin.utils.AdminHostingPermissionHelper;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.IOrgCampusService;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IOrgGradeService;
import com.sqx.app.hosting.db.service.IOrgInstitutionService;
import com.sqx.app.hosting.domain.entity.OrgCampus;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.OrgGrade;
import com.sqx.app.hosting.domain.entity.OrgInstitution;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理端组织架构服务实现。
 */
@Service
public class AdminHostingOrgServiceImpl implements AdminHostingOrgService {

    @Resource
    private IOrgGradeService orgGradeService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private IOrgCampusService orgCampusService;
    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private AdminHostingPermissionHelper adminHostingPermissionHelper;

    @Override
    public List<Map<String, Object>> listGrades(Long institutionId, Long campusId) {
        LambdaQueryWrapper<OrgGrade> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(institutionId != null, OrgGrade::getInstitutionId, institutionId);
        wrapper.orderByAsc(OrgGrade::getSortNo).orderByAsc(OrgGrade::getId);
        List<OrgGrade> grades = orgGradeService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        return grades.stream()
                .filter(g -> adminHostingPermissionHelper.isSuperAdmin()
                        || CollectionUtils.isEmpty(managedCampus)
                        || managedCampus.contains(g.getCampusId()))
                .map(this::toGradeRow)
                .collect(Collectors.toList());
    }

    @Override
    public AdminPageVo pageGrades(AdminPageBo bo) {
        LambdaQueryWrapper<OrgGrade> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getInstitutionId() != null, OrgGrade::getInstitutionId, bo.getInstitutionId());
        wrapper.eq(bo.getCampusId() != null, OrgGrade::getCampusId, bo.getCampusId());
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            wrapper.like(OrgGrade::getName, bo.getKeyword().trim());
        }
        applyGradeCampusScope(wrapper);
        wrapper.orderByAsc(OrgGrade::getSortNo).orderByAsc(OrgGrade::getId);
        IPage<OrgGrade> page = orgGradeService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper);
        AdminPageVo vo = new AdminPageVo();
        vo.setList(page.getRecords().stream().map(this::toGradeRow).collect(Collectors.toList()));
        vo.setTotal(page.getTotal());
        return vo;
    }

    @Override
    public List<Map<String, Object>> listClasses(Long institutionId, Long campusId, Long gradeId) {
        LambdaQueryWrapper<OrgClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(institutionId != null, OrgClass::getInstitutionId, institutionId);
        wrapper.eq(gradeId != null, OrgClass::getGradeId, gradeId);
        wrapper.orderByAsc(OrgClass::getId);
        List<OrgClass> classes = orgClassService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        return classes.stream()
                .filter(c -> adminHostingPermissionHelper.isSuperAdmin()
                        || CollectionUtils.isEmpty(managedCampus)
                        || managedCampus.contains(c.getCampusId()))
                .map(this::toClassRow)
                .collect(Collectors.toList());
    }

    @Override
    public AdminPageVo pageClasses(AdminPageBo bo) {
        LambdaQueryWrapper<OrgClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getInstitutionId() != null, OrgClass::getInstitutionId, bo.getInstitutionId());
        wrapper.eq(bo.getCampusId() != null, OrgClass::getCampusId, bo.getCampusId());
        wrapper.eq(bo.getGradeId() != null, OrgClass::getGradeId, bo.getGradeId());
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            wrapper.like(OrgClass::getName, bo.getKeyword().trim());
        } else if (StringUtils.isNotBlank(bo.getClassName())) {
            wrapper.like(OrgClass::getName, bo.getClassName().trim());
        }
        applyClassCampusScope(wrapper);
        wrapper.orderByAsc(OrgClass::getId);
        IPage<OrgClass> page = orgClassService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper);
        AdminPageVo vo = new AdminPageVo();
        vo.setList(page.getRecords().stream().map(this::toClassRow).collect(Collectors.toList()));
        vo.setTotal(page.getTotal());
        return vo;
    }

    private void applyGradeCampusScope(LambdaQueryWrapper<OrgGrade> wrapper) {
        if (adminHostingPermissionHelper.isSuperAdmin()) {
            return;
        }
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (CollectionUtils.isEmpty(managedCampus)) {
            return;
        }
        wrapper.in(OrgGrade::getCampusId, managedCampus);
    }

    private void applyClassCampusScope(LambdaQueryWrapper<OrgClass> wrapper) {
        if (adminHostingPermissionHelper.isSuperAdmin()) {
            return;
        }
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (CollectionUtils.isEmpty(managedCampus)) {
            return;
        }
        wrapper.in(OrgClass::getCampusId, managedCampus);
    }

    @Override
    public void saveGrade(AdminGradeSaveBo bo) {
        if (StringUtils.isBlank(bo.getName())) {
            throw new BizException("年级名称不能为空");
        }
        Long institutionId = bo.getInstitutionId();
        if (institutionId == null && bo.getCampusId() != null) {
            OrgCampus campus = orgCampusService.getById(bo.getCampusId());
            if (campus == null) {
                throw new BizException("校区不存在");
            }
            institutionId = campus.getInstitutionId();
        }
        if (institutionId == null) {
            throw new BizException("学校ID不能为空");
        }
        Long campusId = resolveDefaultCampusId(institutionId);
        adminHostingPermissionHelper.validateCampusAccess(campusId);
        OrgGrade entity = new OrgGrade();
        entity.setInstitutionId(institutionId);
        entity.setCampusId(campusId);
        entity.setName(bo.getName().trim());
        entity.setSortNo(bo.getSortNo() == null ? 0 : bo.getSortNo());
        entity.setStatus(bo.getStatus() == null ? HostingConstant.STATUS_NORMAL : bo.getStatus());
        orgGradeService.save(entity);
    }

    @Override
    public void updateGrade(AdminGradeSaveBo bo) {
        if (bo.getId() == null) {
            throw new BizException("年级ID不能为空");
        }
        OrgGrade entity = orgGradeService.getById(bo.getId());
        if (entity == null) {
            throw new BizException(HostingError.GRADE_NOT_FOUND);
        }
        adminHostingPermissionHelper.validateCampusAccess(entity.getCampusId());
        if (bo.getInstitutionId() != null && !bo.getInstitutionId().equals(entity.getInstitutionId())) {
            adminHostingPermissionHelper.validateCampusAccess(resolveDefaultCampusId(bo.getInstitutionId()));
            entity.setInstitutionId(bo.getInstitutionId());
            entity.setCampusId(resolveDefaultCampusId(bo.getInstitutionId()));
        }
        if (StringUtils.isNotBlank(bo.getName())) {
            entity.setName(bo.getName().trim());
        }
        if (bo.getSortNo() != null) {
            entity.setSortNo(bo.getSortNo());
        }
        if (bo.getStatus() != null) {
            entity.setStatus(bo.getStatus());
        }
        orgGradeService.updateById(entity);
    }

    @Override
    public void deleteGrade(Long id) {
        OrgGrade entity = orgGradeService.getById(id);
        if (entity == null) {
            return;
        }
        adminHostingPermissionHelper.validateCampusAccess(entity.getCampusId());
        long classCount = orgClassService.count(new LambdaQueryWrapper<OrgClass>().eq(OrgClass::getGradeId, id));
        if (classCount > 0) {
            throw new BizException("该年级下存在班级，无法删除");
        }
        orgGradeService.removeById(id);
    }

    private Map<String, Object> toGradeRow(OrgGrade grade) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", grade.getId());
        row.put("gradeId", grade.getId());
        row.put("gradeName", grade.getName());
        row.put("name", grade.getName());
        row.put("institutionId", grade.getInstitutionId());
        row.put("schoolId", grade.getInstitutionId());
        row.put("sortNo", grade.getSortNo());
        row.put("status", grade.getStatus());
        OrgInstitution institution = orgInstitutionService.getById(grade.getInstitutionId());
        row.put("schoolName", institution == null ? "" : institution.getName());
        return row;
    }

    private Map<String, Object> toClassRow(OrgClass clazz) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", clazz.getId());
        row.put("classId", clazz.getId());
        row.put("className", clazz.getName());
        row.put("name", clazz.getName());
        row.put("institutionId", clazz.getInstitutionId());
        row.put("schoolId", clazz.getInstitutionId());
        row.put("gradeId", clazz.getGradeId());
        row.put("status", clazz.getStatus());
        row.put("studentCount", clazz.getStudentCount());
        OrgInstitution institution = orgInstitutionService.getById(clazz.getInstitutionId());
        row.put("schoolName", institution == null ? "" : institution.getName());
        if (clazz.getGradeId() != null) {
            OrgGrade grade = orgGradeService.getById(clazz.getGradeId());
            row.put("gradeName", grade == null ? clazz.getGrade() : grade.getName());
        } else {
            row.put("gradeName", clazz.getGrade());
        }
        return row;
    }

    @Override
    public Long resolveDefaultCampusId(Long institutionId) {
        return resolveDefaultCampusIdInternal(institutionId);
    }

    /**
     * 学校即校区：每个学校对应一个默认校区记录，供内部数据关联使用。
     */
    private Long resolveDefaultCampusIdInternal(Long institutionId) {
        OrgCampus campus = orgCampusService.getOne(new LambdaQueryWrapper<OrgCampus>()
                .eq(OrgCampus::getInstitutionId, institutionId)
                .orderByAsc(OrgCampus::getId)
                .last("limit 1"));
        if (campus != null) {
            return campus.getId();
        }
        OrgInstitution institution = orgInstitutionService.getById(institutionId);
        if (institution == null) {
            throw new BizException("学校不存在");
        }
        campus = new OrgCampus();
        campus.setInstitutionId(institutionId);
        campus.setName(institution.getName());
        campus.setAddress(StringUtils.defaultString(institution.getAddress()));
        campus.setStatus(HostingConstant.STATUS_NORMAL);
        orgCampusService.save(campus);
        return campus.getId();
    }
}
