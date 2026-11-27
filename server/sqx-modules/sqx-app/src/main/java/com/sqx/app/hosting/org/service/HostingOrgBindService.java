package com.sqx.app.hosting.org.service;

import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.OrgGrade;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.vo.ClassTeacherBriefVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;

import java.util.List;

/**
 * 托管组织架构绑定服务。
 */
public interface HostingOrgBindService {

    OrgGrade requireGrade(Long gradeId);

    OrgClass requireClass(Long classId);

    void syncStudentOrgFromClass(StudentProfile student, OrgClass clazz);

    void bindStudentClass(Long studentId, Long classId);

    void rebindStudentClass(Long studentId, Long classId);

    void removeStudentFromClass(Long studentId, Long classId);

    void bindTeacherClasses(Long teacherUserId, List<Long> classIds);

    /**
     * 查询班级关联的全部教师（班主任优先）。
     */
    List<ClassTeacherBriefVo> listTeachersByClassId(Long classId);

    OrgHierarchyVo buildHierarchyByClassId(Long classId);

    OrgHierarchyVo buildHierarchyByStudentId(Long studentId);
}
