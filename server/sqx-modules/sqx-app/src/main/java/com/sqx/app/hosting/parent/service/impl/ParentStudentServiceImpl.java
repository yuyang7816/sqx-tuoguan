package com.sqx.app.hosting.parent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.bo.ParentBindChildBo;
import com.sqx.app.hosting.domain.bo.ParentStudentUpdateBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.GuardianVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.app.hosting.homework.service.ParentHomeworkService;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.app.hosting.parent.service.ParentStudentService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.HostingStudentNoHelper;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Parent Student Service 服务实现。
 */
@Service
public class ParentStudentServiceImpl implements ParentStudentService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private IStudentGuardianService iStudentGuardianService;
    @Resource
    private HostingOrgBindService hostingOrgBindService;
    @Resource
    private HostingAccountService hostingAccountService;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private HostingContractService hostingContractService;
    @Resource
    private HostingStudentNoHelper hostingStudentNoHelper;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private ParentHomeworkService parentHomeworkService;
    @Resource
    private IOrgInstitutionService iOrgInstitutionService;

    @Override
    public List<StudentBriefVo> list() {
        hostingContextHelper.requireParent();
        List<Long> studentIds = hostingContextHelper.getParentStudentIds();
        if (CollectionUtils.isEmpty(studentIds)) {
            return new ArrayList<>();
        }
        List<StudentProfile> profiles = iStudentProfileService.listByIds(studentIds);
        return profiles.stream().map(this::toBriefVo).collect(Collectors.toList());
    }

    @Override
    public StudentDetailVo detail(StudentInfoBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());

        StudentProfile profile = iStudentProfileService.getById(bo.getStudentId());
        if (Objects.isNull(profile)) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        return toDetailVo(profile);
    }

    @Override
    public SchoolDetailVo schoolOfStudent(StudentInfoBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        StudentProfile profile = iStudentProfileService.getById(bo.getStudentId());
        if (Objects.isNull(profile)) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        Long schoolId = profile.getInstitutionId();
        if (schoolId == null && profile.getClassId() != null) {
            OrgHierarchyVo orgInfo = hostingOrgBindService.buildHierarchyByClassId(profile.getClassId());
            schoolId = orgInfo.getSchoolId();
        }
        if (schoolId == null) {
            throw new BizException("该学员尚未绑定学校");
        }
        OrgInstitution school = iOrgInstitutionService.getById(schoolId);
        if (school == null) {
            throw new BizException("学校不存在");
        }
        SchoolDetailVo vo = new SchoolDetailVo();
        vo.setSchoolId(school.getId());
        vo.setSchoolName(school.getName());
        vo.setSchoolImage(school.getLogo());
        vo.setContactPhone(school.getContactPhone());
        vo.setAddress(school.getAddress());
        vo.setLongitude(school.getLongitude());
        vo.setLatitude(school.getLatitude());
        vo.setStatus(school.getStatus());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentDetailVo bindChild(ParentBindChildBo bo) {
        hostingContextHelper.requireParent();
        Long parentUserId = hostingContextHelper.getCurrentUserId();
        hostingOrgBindService.requireClass(bo.getClassId());

        StudentProfile profile = new StudentProfile();
        profile.setName(bo.getStudentName().trim());
        profile.setStudentNo(StringUtils.isNotBlank(bo.getStudentNo())
                ? bo.getStudentNo().trim()
                : hostingStudentNoHelper.generateUniqueStudentNo());
        profile.setSex(bo.getSex());
        if (StringUtils.isNotBlank(bo.getAvatar())) {
            profile.setAvatar(bo.getAvatar().trim());
        }
        profile.setStatus(HostingConstant.STATUS_NORMAL);
        iStudentProfileService.save(profile);
        hostingOrgBindService.bindStudentClass(profile.getId(), bo.getClassId());
        hostingAccountService.bindStudentParent(profile.getId(), parentUserId,
                StringUtils.defaultIfBlank(bo.getRelation(), "监护人"), true);
        StudentProfile bound = iStudentProfileService.getById(profile.getId());
        ParentProfile parent = iParentProfileService.getOne(new QueryWrapper<ParentProfile>().lambda()
                .eq(ParentProfile::getUserId, parentUserId)
                .last("limit 1"));
        hostingContractService.bindPendingFirstPackageIfAny(parent, bound);
        return toDetailVo(bound);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentDetailVo updateChild(ParentStudentUpdateBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        StudentProfile profile = iStudentProfileService.getById(bo.getStudentId());
        if (Objects.isNull(profile)) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (bo.getAvatar() != null) {
            profile.setAvatar(StringUtils.trimToEmpty(bo.getAvatar()));
            iStudentProfileService.updateById(profile);
        }
        return toDetailVo(iStudentProfileService.getById(profile.getId()));
    }

    @Override
    public PackageDetailVo packageDetail(PackageInfoBo bo) {
        return hostingContractService.packageDetailForParent(bo);
    }

    private StudentDetailVo toDetailVo(StudentProfile profile) {
        StudentDetailVo vo = new StudentDetailVo();
        BeanUtils.copyProperties(profile, vo);
        vo.setStudentId(profile.getId());
        vo.setAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
        fillOrgInfo(vo, profile);
        QueryWrapper<StudentGuardian> gqw = new QueryWrapper<>();
        gqw.lambda().eq(StudentGuardian::getStudentId, profile.getId());
        List<StudentGuardian> guardians = iStudentGuardianService.list(gqw);
        List<GuardianVo> guardianVos = new ArrayList<>();
        for (StudentGuardian g : guardians) {
            GuardianVo gv = new GuardianVo();
            gv.setGuardianId(g.getId());
            gv.setName(g.getName());
            gv.setRelation(g.getRelation());
            gv.setPhone(g.getPhone());
            gv.setAvatar(HostingAvatarHelper.resolve(g.getAvatar()));
            guardianVos.add(gv);
        }
        vo.setGuardians(guardianVos);
        fillContract(vo, profile.getId());
        fillStudentStatus(vo, profile);
        vo.setPendingHomeworkCount(parentHomeworkService.countPending(profile.getId()));
        return vo;
    }

    private void fillContract(StudentDetailVo vo, Long studentId) {
        StudentContractVo contract = hostingContractService.getStudentContract(studentId);
        vo.setContract(contract);
        if (contract == null) {
            return;
        }
        vo.setContractRemainingDays(contract.getRemainingDays());
        if (StringUtils.isNotBlank(contract.getPackageName())) {
            vo.setPackageName(contract.getPackageName());
        }
        if (contract.getExpireDate() != null) {
            vo.setContractExpire(contract.getExpireDate());
        }
    }

    private void fillStudentStatus(StudentDetailVo vo, StudentProfile profile) {
        StudentStatus studentStatus = hostingStudentStatusService.resolveToday(profile);
        vo.setStudentStatus(studentStatus.getCode());
        vo.setStudentStatusText(studentStatus.getDesc());
        hostingStudentStatusService.fillCurrentLeaveInfo(vo, profile.getId());
    }

    private StudentBriefVo toBriefVo(StudentProfile p) {
        StudentBriefVo sv = new StudentBriefVo();
        BeanUtils.copyProperties(p, sv);
        sv.setStudentId(p.getId());
        sv.setAvatar(HostingAvatarHelper.resolve(p.getAvatar()));
        fillOrgInfo(sv, p);
        StudentStatus studentStatus = hostingStudentStatusService.resolveToday(p);
        sv.setStudentStatus(studentStatus.getCode());
        sv.setStudentStatusText(studentStatus.getDesc());
        sv.setPendingHomeworkCount(parentHomeworkService.countPending(p.getId()));
        StudentContractVo contract = hostingContractService.getStudentContract(p.getId());
        if (contract == null) {
            sv.setNeedSelectPackage(true);
        } else {
            sv.setPackageName(contract.getPackageName());
            sv.setContractExpire(contract.getExpireDate());
            sv.setContractRemainingDays(contract.getRemainingDays());
            sv.setContractStatusText(contract.getStatusText());
            boolean active = Objects.equals(contract.getStatus(), 2)
                    && (contract.getExpireDate() == null || !contract.getExpireDate().isBefore(LocalDate.now()));
            sv.setNeedSelectPackage(!active && contract.getPackageId() == null);
        }
        return sv;
    }

    private void fillOrgInfo(StudentBriefVo vo, StudentProfile profile) {
        if (profile.getClassId() == null) {
            return;
        }
        OrgHierarchyVo orgInfo = hostingOrgBindService.buildHierarchyByClassId(profile.getClassId());
        vo.setClassId(orgInfo.getClassId());
        vo.setClassName(orgInfo.getClassName());
        vo.setGradeId(orgInfo.getGradeId());
        vo.setGradeName(orgInfo.getGradeName());
        vo.setSchoolId(orgInfo.getSchoolId());
        vo.setSchoolName(orgInfo.getSchoolName());
        vo.setSchoolAddress(orgInfo.getSchoolAddress());
        vo.setSchoolLongitude(orgInfo.getSchoolLongitude());
        vo.setSchoolLatitude(orgInfo.getSchoolLatitude());
        vo.setSchoolPhone(orgInfo.getSchoolPhone());
        vo.setTeacherUserId(orgInfo.getTeacherUserId());
        vo.setTeacherName(orgInfo.getTeacherName());
        vo.setTeacherPhone(orgInfo.getTeacherPhone());
        vo.setTeachers(orgInfo.getTeachers());
        vo.setGrade(orgInfo.getGradeName());
    }

    private void fillOrgInfo(StudentDetailVo vo, StudentProfile profile) {
        StudentBriefVo brief = new StudentBriefVo();
        fillOrgInfo(brief, profile);
        vo.setClassId(brief.getClassId());
        vo.setClassName(brief.getClassName());
        vo.setGradeId(brief.getGradeId());
        vo.setGradeName(brief.getGradeName());
        vo.setSchoolId(brief.getSchoolId());
        vo.setSchoolName(brief.getSchoolName());
        vo.setSchoolAddress(brief.getSchoolAddress());
        vo.setSchoolLongitude(brief.getSchoolLongitude());
        vo.setSchoolLatitude(brief.getSchoolLatitude());
        vo.setSchoolPhone(brief.getSchoolPhone());
        vo.setTeacherName(brief.getTeacherName());
        vo.setTeacherPhone(brief.getTeacherPhone());
        vo.setGrade(brief.getGradeName());
        vo.setOrgInfo(hostingOrgBindService.buildHierarchyByClassId(profile.getClassId()));
    }
}
