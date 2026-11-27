package com.sqx.app.hosting.teacher.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.GuardianVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;
import com.sqx.app.hosting.domain.vo.StudentGenderSummaryVo;
import com.sqx.app.hosting.domain.vo.StudentLetterGroupVo;
import com.sqx.app.hosting.domain.vo.TeacherStudentListVo;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.app.hosting.teacher.service.TeacherStudentService;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.app.hosting.utils.HomeworkEligibleStudentHelper;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.common.mybatis.utils.PageUtil;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.HostingNameInitialHelper;
import com.sqx.app.hosting.utils.HostingPhoneHelper;
import com.sqx.app.hosting.utils.HostingStudentNoHelper;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.BeanUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;



/**
 * Teacher Student Service 服务实现。
 */
@Service
public class TeacherStudentServiceImpl implements TeacherStudentService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IStudentClassRelationService iStudentClassRelationService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private IOrgGradeService iOrgGradeService;
    @Resource
    private IStudentGuardianService iStudentGuardianService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private IAttendanceRecordService iAttendanceRecordService;
    @Resource
    private HostingAccountService hostingAccountService;
    @Resource
    private HostingContractService hostingContractService;
    @Resource
    private HostingOrgBindService hostingOrgBindService;
    @Resource
    private HostingStudentNoHelper hostingStudentNoHelper;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HomeworkEligibleStudentHelper homeworkEligibleStudentHelper;

        /**
     * list
     */
public TeacherStudentListVo list(Long classId, String keyword) {
        hostingContextHelper.requireTeacher();
        Long resolvedClassId = hostingContextHelper.resolveTeacherClassId(classId);
        OrgClass clazz = iOrgClassService.getById(resolvedClassId);

        TeacherStudentListVo result = new TeacherStudentListVo();
        result.setClassId(resolvedClassId);
        if (clazz != null) {
            result.setClassName(clazz.getName());
            fillGradeName(result, clazz.getGradeId());
        }

        StudentGenderSummaryVo summary = new StudentGenderSummaryVo();
        summary.setTotal(0);
        summary.setBoys(0);
        summary.setGirls(0);
        summary.setBoyRate(BigDecimal.ZERO);
        summary.setGirlRate(BigDecimal.ZERO);
        result.setSummary(summary);
        result.setGroups(new ArrayList<>());

        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(StudentClassRelation::getClassId, resolvedClassId)
                .eq(StudentClassRelation::getStatus, 1);
        List<Long> studentIds = iStudentClassRelationService.list(qw).stream()
                .map(StudentClassRelation::getStudentId)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(studentIds)) {
            return result;
        }

        List<StudentBriefVo> students = iStudentProfileService.listByIds(studentIds).stream()
                .map(this::toBriefVo)
                .filter(vo -> matchKeyword(vo, keyword))
                .sorted(Comparator
                        .comparing((StudentBriefVo vo) -> vo.getPinyinInitial() == null ? "#" : vo.getPinyinInitial())
                        .thenComparing(StudentBriefVo::getName, Comparator.nullsLast(String::compareTo)))
                .collect(Collectors.toList());

        summary.setTotal(students.size());
        int boys = (int) students.stream().filter(s -> Objects.equals(s.getSex(), 1)).count();
        int girls = (int) students.stream().filter(s -> Objects.equals(s.getSex(), 2)).count();
        summary.setBoys(boys);
        summary.setGirls(girls);
        summary.setBoyRate(calcRate(boys, students.size()));
        summary.setGirlRate(calcRate(girls, students.size()));

        Map<String, List<StudentBriefVo>> grouped = new LinkedHashMap<>();
        for (StudentBriefVo student : students) {
            String letter = StringUtils.defaultIfBlank(student.getPinyinInitial(), "#");
            grouped.computeIfAbsent(letter, key -> new ArrayList<>()).add(student);
        }
        List<StudentLetterGroupVo> groups = grouped.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, List<StudentBriefVo>> e) ->
                        "#".equals(e.getKey()) ? "Z{" : e.getKey()))
                .map(entry -> {
                    StudentLetterGroupVo group = new StudentLetterGroupVo();
                    group.setLetter(entry.getKey());
                    group.setStudents(entry.getValue());
                    return group;
                })
                .collect(Collectors.toList());
        result.setGroups(groups);
        return result;
    }

    @Override
    public IPage<StudentBriefVo> picker(TeacherStudentPageBo bo) {
        hostingContextHelper.requireTeacher();
        Long resolvedClassId = hostingContextHelper.resolveTeacherClassId(bo.getClassId());
        List<Long> studentIds = listClassStudentIds(resolvedClassId);
        if ("homework".equalsIgnoreCase(bo.getScope())) {
            studentIds = homeworkEligibleStudentHelper.filterEligibleStudentIds(studentIds, LocalDate.now());
        }
        if (CollectionUtils.isEmpty(studentIds)) {
            Page<StudentBriefVo> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(emptyPage, new ArrayList<>());
        }
        List<StudentBriefVo> students = iStudentProfileService.listByIds(studentIds).stream()
                .map(this::toBriefVo)
                .filter(vo -> matchKeyword(vo, bo.getKeyword()))
                .sorted(Comparator
                        .comparing((StudentBriefVo vo) -> vo.getPinyinInitial() == null ? "#" : vo.getPinyinInitial())
                        .thenComparing(StudentBriefVo::getName, Comparator.nullsLast(String::compareTo)))
                .collect(Collectors.toList());
        Page<StudentBriefVo> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        return PageUtil.manualPage(page, students);
    }

    private List<Long> listClassStudentIds(Long classId) {
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(StudentClassRelation::getClassId, classId)
                .eq(StudentClassRelation::getStatus, 1);
        return iStudentClassRelationService.list(qw).stream()
                .map(StudentClassRelation::getStudentId)
                .distinct()
                .collect(Collectors.toList());
    }

        /**
     * detail
     */
public StudentDetailVo detail(StudentInfoBo bo) {
        hostingContextHelper.requireTeacher();
        StudentProfile profile = iStudentProfileService.getById(bo.getStudentId());
        if (Objects.isNull(profile)) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (Objects.nonNull(profile.getClassId())) {
            hostingContextHelper.validateTeacherClassAccess(profile.getClassId());
        }

        StudentDetailVo vo = new StudentDetailVo();
        BeanUtils.copyProperties(profile, vo);
        vo.setStudentId(profile.getId());
        if (Objects.nonNull(profile.getClassId())) {
            OrgClass orgClass = iOrgClassService.getById(profile.getClassId());
            if (Objects.nonNull(orgClass)) {
                vo.setClassId(orgClass.getId());
                vo.setClassName(orgClass.getName());
            }
            OrgHierarchyVo orgInfo = hostingOrgBindService.buildHierarchyByClassId(profile.getClassId());
            vo.setSchoolId(orgInfo.getSchoolId());
            vo.setSchoolName(orgInfo.getSchoolName());
            vo.setSchoolAddress(orgInfo.getSchoolAddress());
            vo.setSchoolLongitude(orgInfo.getSchoolLongitude());
            vo.setSchoolLatitude(orgInfo.getSchoolLatitude());
            vo.setSchoolPhone(orgInfo.getSchoolPhone());
            vo.setOrgInfo(orgInfo);
        }
        QueryWrapper<StudentGuardian> gqw = new QueryWrapper<>();
        gqw.lambda().eq(StudentGuardian::getStudentId, profile.getId());
        List<GuardianVo> guardians = iStudentGuardianService.list(gqw).stream().map(g -> {
            GuardianVo gv = new GuardianVo();
            gv.setGuardianId(g.getId());
            gv.setName(g.getName());
            gv.setRelation(g.getRelation());
            gv.setPhone(g.getPhone());
            gv.setAvatar(HostingAvatarHelper.resolve(g.getAvatar()));
            return gv;
        }).collect(Collectors.toList());
        vo.setGuardians(guardians);
        QueryWrapper<StudentParentRelation> prQw = new QueryWrapper<>();
        prQw.lambda()
                .eq(StudentParentRelation::getStudentId, profile.getId())
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId)
                .last("limit 1");
        StudentParentRelation relation = iStudentParentRelationService.getOne(prQw);
        if (relation != null) {
            vo.setPrimaryParentUserId(relation.getParentUserId());
        }
        StudentContractVo contract = hostingContractService.getStudentContract(profile.getId());
        vo.setContract(contract);
        if (contract != null) {
            vo.setContractRemainingDays(contract.getRemainingDays());
            if (StringUtils.isNotBlank(contract.getPackageName())) {
                vo.setPackageName(contract.getPackageName());
            }
            if (contract.getExpireDate() != null) {
                vo.setContractExpire(contract.getExpireDate());
            }
        }
        fillStudentStatus(vo, profile);
        return vo;
    }

    private void fillStudentStatus(StudentDetailVo vo, StudentProfile profile) {
        StudentStatus studentStatus = hostingStudentStatusService.resolveToday(profile);
        vo.setStudentStatus(studentStatus.getCode());
        vo.setStudentStatusText(studentStatus.getDesc());
        hostingStudentStatusService.fillCurrentLeaveInfo(vo, profile.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TeacherStudentCreateBo bo) {
        hostingContextHelper.requireTeacher();
        Long classId = bo.getClassId();
        if (classId == null) {
            classId = hostingContextHelper.resolveTeacherClassId(null);
        }
        OrgClass clazz = iOrgClassService.getById(classId);
        if (clazz == null) {
            throw new BizException(HostingError.CLASS_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(classId);
        StudentProfile profile = new StudentProfile();
        profile.setName(bo.getName());
        profile.setAvatar(bo.getAvatar());
        if (bo.getSex() == 1) {
            profile.setSex(1);
        } else if (bo.getSex() == 2) {
            profile.setSex(2);
        }
        profile.setBirthday(bo.getBirthday());
        profile.setHeight(bo.getHeight());
        profile.setWeight(bo.getWeight());
        profile.setStudentNo(hostingStudentNoHelper.generateUniqueStudentNo());
        profile.setStatus(HostingConstant.STATUS_NORMAL);
        if (bo.getClassId() != null) {
            hostingOrgBindService.syncStudentOrgFromClass(profile, clazz);
            profile.setGroupName(StringUtils.defaultIfBlank(bo.getClassName(), clazz.getName()));
        } else {
            profile.setGrade(bo.getGrade());
            profile.setGroupName(StringUtils.defaultIfBlank(bo.getClassName(), clazz.getName()));
            profile.setClassId(clazz.getId());
            profile.setInstitutionId(clazz.getInstitutionId());
            profile.setCampusId(clazz.getCampusId());
            profile.setGradeId(clazz.getGradeId());
        }
        iStudentProfileService.save(profile);
        StudentClassRelation relation = new StudentClassRelation();
        relation.setStudentId(profile.getId());
        relation.setClassId(classId);
        relation.setStatus(HostingConstant.STATUS_NORMAL);
        iStudentClassRelationService.save(relation);
        String parentPhone = StringUtils.defaultIfBlank(bo.getParentPhone(),
                StringUtils.defaultIfBlank(bo.getPhone(), bo.getGuardianPhone()));
        if (StringUtils.isBlank(parentPhone)) {
            throw new BizException("家长手机号不能为空");
        }
        String parentName = StringUtils.defaultIfBlank(bo.getParentName(), bo.getGuardianName());
        StudentGuardian guardian = new StudentGuardian();
        guardian.setStudentId(profile.getId());
        guardian.setName(HostingPhoneHelper.resolveNickname(parentName, parentPhone));
        guardian.setRelation("监护人");
        guardian.setPhone(parentPhone.trim());
        guardian.setAvatar(bo.getParentAvatar());
        guardian.setStatus(HostingConstant.STATUS_NORMAL);
        iStudentGuardianService.save(guardian);
        ParentProfile parent = iParentProfileService.getOne(new QueryWrapper<ParentProfile>().lambda()
                .eq(ParentProfile::getPhone, parentPhone.trim())
                .last("limit 1"));
        if (parent != null && parent.getUserId() != null) {
            hostingAccountService.bindStudentParent(profile.getId(), parent.getUserId(), "监护人", true);
            StudentProfile bound = iStudentProfileService.getById(profile.getId());
            hostingContractService.bindPendingFirstPackageIfAny(parent, bound);
        }
        return profile.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(TeacherStudentUpdateBo bo) {
        hostingContextHelper.requireTeacher();
        StudentProfile profile = iStudentProfileService.getById(bo.getStudentId());
        if (Objects.isNull(profile)) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (Objects.nonNull(profile.getClassId())) {
            hostingContextHelper.validateTeacherClassAccess(profile.getClassId());
        }
        if (bo.getClassId() != null) {
            hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
            hostingOrgBindService.rebindStudentClass(bo.getStudentId(), bo.getClassId());
            profile = iStudentProfileService.getById(bo.getStudentId());
        }
        if (StringUtils.isNotBlank(bo.getName())) {
            profile.setName(bo.getName());
        }
        if (bo.getAvatar() != null) {
            profile.setAvatar(bo.getAvatar());
        }
        if (bo.getSex() == 1) {
            profile.setSex(1);
        } else if (bo.getSex() == 2) {
            profile.setSex(2);
        }
        if (bo.getBirthday() != null) {
            profile.setBirthday(bo.getBirthday());
        }
        if (bo.getHeight() != null) {
            profile.setHeight(bo.getHeight());
        }
        if (bo.getWeight() != null) {
            profile.setWeight(bo.getWeight());
        }
        if (bo.getClassId() == null && StringUtils.isNotBlank(bo.getGrade())) {
            profile.setGrade(bo.getGrade());
        }
        if (StringUtils.isNotBlank(bo.getClassName())) {
            profile.setGroupName(bo.getClassName());
        } else if (bo.getClassId() != null) {
            OrgClass clazz = iOrgClassService.getById(bo.getClassId());
            if (clazz != null) {
                profile.setGroupName(clazz.getName());
            }
        }
        if (StringUtils.isNotBlank(bo.getRemark())) {
            profile.setComment(bo.getRemark());
        }
        if (bo.getAllergyHistory() != null) {
            profile.setAllergyHistory(bo.getAllergyHistory());
        }
        if (bo.getHealthNote() != null) {
            profile.setHealthNote(bo.getHealthNote());
        }
        iStudentProfileService.updateById(profile);
        if (bo.getParentAvatar() != null) {
            hostingAccountService.updatePrimaryParentAvatar(profile.getId(), bo.getParentAvatar());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeFromClass(StudentClassRemoveBo bo) {
        hostingContextHelper.requireTeacher();
        StudentProfile profile = requireTeacherStudent(bo.getStudentId());
        Long classId = bo.getClassId() != null ? bo.getClassId() : profile.getClassId();
        if (classId == null) {
            throw new BizException(HostingError.STUDENT_CLASS_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(classId);
        hostingOrgBindService.removeStudentFromClass(bo.getStudentId(), classId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateHealth(StudentHealthUpdateBo bo) {
        StudentProfile profile = requireTeacherStudent(bo.getStudentId());
        if (bo.getAllergyHistory() != null) {
            profile.setAllergyHistory(bo.getAllergyHistory());
        }
        if (bo.getHealthNote() != null) {
            profile.setHealthNote(bo.getHealthNote());
        }
        iStudentProfileService.updateById(profile);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveGuardian(GuardianSaveBo bo) {
        requireTeacherStudent(bo.getStudentId());
        StudentGuardian guardian;
        if (bo.getGuardianId() != null) {
            guardian = iStudentGuardianService.getById(bo.getGuardianId());
            if (guardian == null || !Objects.equals(guardian.getStudentId(), bo.getStudentId())) {
                throw new BizException(HostingError.INFO_NOT_FOUND);
            }
        } else {
            guardian = new StudentGuardian();
            guardian.setStudentId(bo.getStudentId());
            guardian.setStatus(HostingConstant.STATUS_NORMAL);
        }
        if (StringUtils.isNotBlank(bo.getName())) {
            guardian.setName(bo.getName());
        }
        if (bo.getRelation() != null) {
            guardian.setRelation(bo.getRelation());
        }
        if (bo.getPhone() != null) {
            guardian.setPhone(bo.getPhone());
        }
        if (bo.getAvatar() != null) {
            guardian.setAvatar(bo.getAvatar());
        }
        if (guardian.getId() == null) {
            iStudentGuardianService.save(guardian);
        } else {
            iStudentGuardianService.updateById(guardian);
        }
        return guardian.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteGuardian(GuardianDeleteBo bo) {
        requireTeacherStudent(bo.getStudentId());
        StudentGuardian guardian = iStudentGuardianService.getById(bo.getGuardianId());
        if (guardian == null || !Objects.equals(guardian.getStudentId(), bo.getStudentId())) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        iStudentGuardianService.removeById(guardian.getId());
    }

    @Override
    public StudentContractVo assignPackage(AssignPackageBo bo) {
        return hostingContractService.assignPackage(bo);
    }

    @Override
    public List<PackageDetailVo> listPackages(Long schoolId) {
        return hostingContractService.listPackagesBySchool(schoolId);
    }

    @Override
    public PackageDetailVo packageDetail(PackageInfoBo bo) {
        hostingContextHelper.requireTeacher();
        return hostingContractService.packageDetail(bo);
    }

    private StudentProfile requireTeacherStudent(Long studentId) {
        hostingContextHelper.requireTeacher();
        StudentProfile profile = iStudentProfileService.getById(studentId);
        if (profile == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (profile.getClassId() != null) {
            hostingContextHelper.validateTeacherClassAccess(profile.getClassId());
        }
        return profile;
    }

    private StudentBriefVo toBriefVo(StudentProfile p) {
        StudentBriefVo sv = new StudentBriefVo();
        BeanUtils.copyProperties(p, sv);
        sv.setStudentId(p.getId());
        sv.setPinyinInitial(HostingNameInitialHelper.resolveInitial(p.getName()));
        if (Objects.nonNull(p.getClassId())) {
            OrgClass orgClass = iOrgClassService.getById(p.getClassId());
            if (Objects.nonNull(orgClass)) {
                sv.setClassName(orgClass.getName());
                if (orgClass.getGradeId() != null) {
                    OrgGrade grade = iOrgGradeService.getById(orgClass.getGradeId());
                    sv.setGradeId(orgClass.getGradeId());
                    sv.setGradeName(grade == null ? orgClass.getGrade() : grade.getName());
                }
            }
        }
        StudentStatus studentStatus = hostingStudentStatusService.resolveToday(p);
        sv.setStudentStatus(studentStatus.getCode());
        sv.setStudentStatusText(studentStatus.getDesc());
        StudentContractVo contract = hostingContractService.getStudentContract(p.getId());
        if (contract != null) {
            sv.setContractExpire(contract.getExpireDate());
            sv.setContractRemainingDays(contract.getRemainingDays());
            sv.setPackageName(contract.getPackageName());
            sv.setContractStatusText(contract.getStatusText());
        }
        return sv;
    }

    private void fillGradeName(TeacherStudentListVo result, Long gradeId) {
        if (gradeId == null) {
            return;
        }
        OrgGrade grade = iOrgGradeService.getById(gradeId);
        if (grade != null) {
            result.setGradeName(grade.getName());
        }
    }

    private BigDecimal calcRate(int count, int total) {
        if (total <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(count)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    private boolean matchKeyword(StudentBriefVo vo, String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return true;
        }
        String trimmed = keyword.trim();
        return StringUtils.contains(vo.getName(), trimmed)
                || StringUtils.contains(vo.getStudentNo(), trimmed);
    }
}
