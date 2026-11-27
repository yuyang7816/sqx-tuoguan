package com.sqx.app.hosting.org.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.ClassTeacherBriefVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 托管组织架构绑定服务实现。
 */
@Service
public class HostingOrgBindServiceImpl implements HostingOrgBindService {

    @Resource
    private IOrgGradeService orgGradeService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private IOrgCampusService orgCampusService;
    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IStudentClassRelationService studentClassRelationService;
    @Resource
    private ITeacherClassRelationService teacherClassRelationService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private ITeacherCampusService teacherCampusService;

    @Override
    public OrgGrade requireGrade(Long gradeId) {
        if (gradeId == null) {
            throw new BizException(HostingError.GRADE_NOT_FOUND);
        }
        OrgGrade grade = orgGradeService.getById(gradeId);
        if (grade == null) {
            throw new BizException(HostingError.GRADE_NOT_FOUND);
        }
        return grade;
    }

    @Override
    public OrgClass requireClass(Long classId) {
        if (classId == null) {
            throw new BizException(HostingError.CLASS_NOT_FOUND);
        }
        OrgClass clazz = orgClassService.getById(classId);
        if (clazz == null) {
            throw new BizException(HostingError.CLASS_NOT_FOUND);
        }
        return clazz;
    }

    @Override
    public void syncStudentOrgFromClass(StudentProfile student, OrgClass clazz) {
        student.setClassId(clazz.getId());
        student.setCampusId(clazz.getCampusId());
        student.setInstitutionId(clazz.getInstitutionId());
        student.setGradeId(clazz.getGradeId());
        if (clazz.getGradeId() != null) {
            OrgGrade grade = orgGradeService.getById(clazz.getGradeId());
            student.setGrade(grade == null ? clazz.getGrade() : grade.getName());
        } else {
            student.setGrade(clazz.getGrade());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindStudentClass(Long studentId, Long classId) {
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (student.getClassId() != null && !Objects.equals(student.getClassId(), classId)) {
            throw new BizException(HostingError.STUDENT_CLASS_EXISTS);
        }
        Long oldClassId = student.getClassId();
        OrgClass clazz = requireClass(classId);
        syncStudentOrgFromClass(student, clazz);
        studentProfileService.updateById(student);

        studentClassRelationService.remove(new LambdaQueryWrapper<StudentClassRelation>()
                .eq(StudentClassRelation::getStudentId, studentId));
        StudentClassRelation relation = new StudentClassRelation();
        relation.setStudentId(studentId);
        relation.setClassId(classId);
        relation.setStatus(HostingConstant.STATUS_NORMAL);
        studentClassRelationService.save(relation);

        refreshClassStudentCount(classId);
        if (oldClassId != null && !Objects.equals(oldClassId, classId)) {
            refreshClassStudentCount(oldClassId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rebindStudentClass(Long studentId, Long classId) {
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        Long oldClassId = student.getClassId();
        OrgClass clazz = requireClass(classId);
        syncStudentOrgFromClass(student, clazz);
        studentProfileService.updateById(student);
        studentClassRelationService.remove(new LambdaQueryWrapper<StudentClassRelation>()
                .eq(StudentClassRelation::getStudentId, studentId));
        StudentClassRelation relation = new StudentClassRelation();
        relation.setStudentId(studentId);
        relation.setClassId(classId);
        relation.setStatus(HostingConstant.STATUS_NORMAL);
        studentClassRelationService.save(relation);
        refreshClassStudentCount(classId);
        if (oldClassId != null && !Objects.equals(oldClassId, classId)) {
            refreshClassStudentCount(oldClassId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeStudentFromClass(Long studentId, Long classId) {
        if (studentId == null || classId == null) {
            throw new BizException(HostingError.STUDENT_CLASS_NOT_FOUND);
        }
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        requireClass(classId);
        StudentClassRelation relation = studentClassRelationService.getOne(new LambdaQueryWrapper<StudentClassRelation>()
                .eq(StudentClassRelation::getStudentId, studentId)
                .eq(StudentClassRelation::getClassId, classId)
                .eq(StudentClassRelation::getStatus, HostingConstant.STATUS_NORMAL)
                .last("limit 1"));
        if (relation == null) {
            throw new BizException(HostingError.STUDENT_CLASS_NOT_FOUND);
        }
        relation.setStatus(HostingConstant.STATUS_DISABLED);
        studentClassRelationService.updateById(relation);

        if (Objects.equals(student.getClassId(), classId)) {
            student.setClassId(null);
            student.setGradeId(null);
            student.setGrade(null);
            student.setGroupName(null);
            studentProfileService.updateById(student);
        }
        refreshClassStudentCount(classId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTeacherClasses(Long teacherUserId, List<Long> classIds) {
        if (teacherUserId == null || CollectionUtils.isEmpty(classIds)) {
            return;
        }
        List<Long> distinctClassIds = classIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (distinctClassIds.isEmpty()) {
            return;
        }
        List<OrgClass> classes = orgClassService.listByIds(distinctClassIds);
        if (classes.size() != distinctClassIds.size()) {
            throw new BizException(HostingError.CLASS_NOT_FOUND);
        }
        Long institutionId = null;
        Set<Long> campusIds = new HashSet<>();
        for (OrgClass clazz : classes) {
            if (clazz.getCampusId() != null) {
                campusIds.add(clazz.getCampusId());
            }
            if (institutionId == null) {
                institutionId = clazz.getInstitutionId();
            } else if (!Objects.equals(institutionId, clazz.getInstitutionId())) {
                throw new BizException(HostingError.CLASS_CAMPUS_MISMATCH);
            }
        }
        Long campusId = campusIds.isEmpty() ? null : campusIds.iterator().next();
        TeacherProfile profile = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getUserId, teacherUserId).last("limit 1"));
        if (profile != null) {
            profile.setInstitutionId(institutionId);
            profile.setCampusId(campusId);
            teacherProfileService.updateById(profile);
        }
        campusIds.forEach(id -> saveTeacherCampus(teacherUserId, id));

        teacherClassRelationService.remove(new LambdaQueryWrapper<TeacherClassRelation>()
                .eq(TeacherClassRelation::getTeacherUserId, teacherUserId));
        for (Long classId : distinctClassIds) {
            boolean hasHead = teacherClassRelationService.count(new LambdaQueryWrapper<TeacherClassRelation>()
                    .eq(TeacherClassRelation::getClassId, classId)
                    .eq(TeacherClassRelation::getIsHead, 1)) > 0;
            TeacherClassRelation relation = new TeacherClassRelation();
            relation.setTeacherUserId(teacherUserId);
            relation.setClassId(classId);
            relation.setIsHead(hasHead ? 0 : 1);
            teacherClassRelationService.save(relation);
        }
    }

    @Override
    public List<ClassTeacherBriefVo> listTeachersByClassId(Long classId) {
        if (classId == null) {
            return new ArrayList<>();
        }
        List<TeacherClassRelation> relations = teacherClassRelationService.list(new LambdaQueryWrapper<TeacherClassRelation>()
                .eq(TeacherClassRelation::getClassId, classId)
                .orderByDesc(TeacherClassRelation::getIsHead)
                .orderByAsc(TeacherClassRelation::getId));
        if (CollectionUtils.isEmpty(relations)) {
            return new ArrayList<>();
        }
        Set<Long> teacherUserIds = relations.stream()
                .map(TeacherClassRelation::getTeacherUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (teacherUserIds.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, TeacherProfile> profileMap = teacherProfileService.list(new LambdaQueryWrapper<TeacherProfile>()
                        .in(TeacherProfile::getUserId, teacherUserIds))
                .stream()
                .collect(Collectors.toMap(TeacherProfile::getUserId, Function.identity(), (a, b) -> a));
        List<ClassTeacherBriefVo> result = new ArrayList<>();
        for (TeacherClassRelation relation : relations) {
            TeacherProfile teacher = profileMap.get(relation.getTeacherUserId());
            ClassTeacherBriefVo item = new ClassTeacherBriefVo();
            item.setTeacherUserId(relation.getTeacherUserId());
            item.setIsHead(relation.getIsHead() == null ? 0 : relation.getIsHead());
            if (teacher != null) {
                item.setTeacherId(teacher.getId());
                item.setTeacherName(teacher.getName());
                item.setTeacherPhone(teacher.getPhone());
            }
            result.add(item);
        }
        return result;
    }

    @Override
    public OrgHierarchyVo buildHierarchyByClassId(Long classId) {
        OrgClass clazz = requireClass(classId);
        return buildHierarchy(clazz);
    }

    @Override
    public OrgHierarchyVo buildHierarchyByStudentId(Long studentId) {
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null || student.getClassId() == null) {
            return new OrgHierarchyVo();
        }
        return buildHierarchy(requireClass(student.getClassId()));
    }

    private OrgHierarchyVo buildHierarchy(OrgClass clazz) {
        OrgHierarchyVo vo = new OrgHierarchyVo();
        vo.setSchoolId(clazz.getInstitutionId());
        vo.setGradeId(clazz.getGradeId());
        vo.setClassId(clazz.getId());
        vo.setClassName(clazz.getName());
        if (clazz.getInstitutionId() != null) {
            OrgInstitution institution = orgInstitutionService.getById(clazz.getInstitutionId());
            if (institution != null) {
                vo.setSchoolName(institution.getName());
                vo.setSchoolAddress(institution.getAddress());
                vo.setSchoolLongitude(institution.getLongitude());
                vo.setSchoolLatitude(institution.getLatitude());
                vo.setSchoolPhone(institution.getContactPhone());
            } else {
                vo.setSchoolName("");
            }
        }
        if (clazz.getGradeId() != null) {
            OrgGrade grade = orgGradeService.getById(clazz.getGradeId());
            vo.setGradeName(grade == null ? clazz.getGrade() : grade.getName());
        } else {
            vo.setGradeName(clazz.getGrade());
        }
        List<ClassTeacherBriefVo> teachers = listTeachersByClassId(clazz.getId());
        vo.setTeachers(teachers);
        ClassTeacherBriefVo head = teachers.stream()
                .filter(item -> Objects.equals(item.getIsHead(), 1))
                .findFirst()
                .orElse(teachers.stream().min(Comparator.comparing(ClassTeacherBriefVo::getTeacherUserId,
                        Comparator.nullsLast(Long::compareTo))).orElse(null));
        if (head != null) {
            vo.setTeacherUserId(head.getTeacherUserId());
            vo.setTeacherName(head.getTeacherName());
            vo.setTeacherPhone(head.getTeacherPhone());
        }
        return vo;
    }

    private void refreshClassStudentCount(Long classId) {
        long count = studentProfileService.count(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getClassId, classId)
                .eq(StudentProfile::getStatus, HostingConstant.STATUS_NORMAL));
        OrgClass clazz = orgClassService.getById(classId);
        if (clazz != null) {
            clazz.setStudentCount((int) count);
            orgClassService.updateById(clazz);
        }
    }

    private void saveTeacherCampus(Long teacherUserId, Long campusId) {
        if (campusId == null) {
            return;
        }
        TeacherCampus existing = teacherCampusService.getOne(new LambdaQueryWrapper<TeacherCampus>()
                .eq(TeacherCampus::getTeacherUserId, teacherUserId)
                .eq(TeacherCampus::getCampusId, campusId)
                .last("limit 1"));
        if (existing == null) {
            TeacherCampus row = new TeacherCampus();
            row.setTeacherUserId(teacherUserId);
            row.setCampusId(campusId);
            teacherCampusService.save(row);
        }
    }
}
