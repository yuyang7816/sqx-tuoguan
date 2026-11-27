package com.sqx.app.hosting.utils;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.IHostingUserRoleService;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IStudentParentRelationService;
import com.sqx.app.hosting.db.service.ITeacherClassRelationService;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.entity.HostingUserRole;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.StudentParentRelation;
import com.sqx.app.hosting.domain.entity.TeacherClassRelation;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.shiro.utils.UserContextHolder;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;



/**
 * 托管模块上下文工具。
 * <p>
 * 封装当前登录用户、角色校验，以及家长/教师数据权限范围查询。
 */
@Component
public class HostingContextHelper {

    @Resource
    private IHostingUserRoleService iHostingUserRoleService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private ITeacherClassRelationService iTeacherClassRelationService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private IOrgClassService iOrgClassService;

        /**
     * get Current User Id
     */
public Long getCurrentUserId() {
        return UserContextHolder.getAppUserId();
    }

        /**
     * require Role
     */
public HostingUserRole requireRole(Integer roleType) {
        HostingUserRole role = getRole(roleType);
        if (Objects.isNull(role)) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }
        if (!HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        return role;
    }

        /**
     * get Role
     */
public HostingUserRole getRole(Integer roleType) {
        QueryWrapper<HostingUserRole> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingUserRole::getUserId, getCurrentUserId())
                .eq(HostingUserRole::getRoleType, roleType)
                .last("limit 1");
        return iHostingUserRoleService.getOne(qw);
    }

        /**
     * check Role
     */
public void checkRole(Integer roleType) {
        requireRole(roleType);
    }

        /**
     * get Parent Student Ids
     */
public List<Long> getParentStudentIds() {
        return getParentStudentIds(getCurrentUserId());
    }

        /**
     * get Parent Student Ids
     */
public List<Long> getParentStudentIds(Long parentUserId) {
        QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(StudentParentRelation::getParentUserId, parentUserId);
        List<StudentParentRelation> list = iStudentParentRelationService.list(qw);
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyList();
        }
        return list.stream().map(StudentParentRelation::getStudentId).collect(Collectors.toList());
    }

        /**
     * validate Parent Student Access
     */
public void validateParentStudentAccess(Long studentId) {
        List<Long> studentIds = getParentStudentIds();
        if (!studentIds.contains(studentId)) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
    }

        /**
     * get Teacher Class Ids
     */
public List<Long> getTeacherClassIds() {
        return getTeacherClassIds(getCurrentUserId());
    }

        /**
     * get Teacher Class Ids
     */
    public List<Long> getTeacherClassIds(Long teacherUserId) {
        QueryWrapper<TeacherClassRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherClassRelation::getTeacherUserId, teacherUserId);
        List<TeacherClassRelation> list = iTeacherClassRelationService.list(qw);
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyList();
        }
        List<Long> classIds = list.stream()
                .map(TeacherClassRelation::getClassId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (classIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> existing = iOrgClassService.listByIds(classIds).stream()
                .map(OrgClass::getId)
                .collect(Collectors.toCollection(HashSet::new));
        if (existing.size() != classIds.size()) {
            List<Long> orphans = classIds.stream().filter(id -> !existing.contains(id)).collect(Collectors.toList());
            if (!orphans.isEmpty()) {
                iTeacherClassRelationService.remove(new QueryWrapper<TeacherClassRelation>().lambda()
                        .eq(TeacherClassRelation::getTeacherUserId, teacherUserId)
                        .in(TeacherClassRelation::getClassId, orphans));
            }
        }
        return classIds.stream().filter(existing::contains).collect(Collectors.toList());
    }

        /**
     * validate Teacher Class Access
     */
    public void validateTeacherClassAccess(Long classId) {
        if (!getTeacherClassIds().contains(classId)) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
    }

    /**
     * 解析教师当前操作的班级：优先请求参数，其次资料中的当前班级，最后仅绑定一个班级时自动选中。
     */
    public Long resolveTeacherClassId(Long classId) {
        if (classId != null) {
            validateTeacherClassAccess(classId);
            return classId;
        }
        TeacherProfile profile = getTeacherProfile();
        List<Long> classIds = getTeacherClassIds();
        if (profile != null && profile.getCurrentClassId() != null) {
            if (classIds.contains(profile.getCurrentClassId())) {
                return profile.getCurrentClassId();
            }
            // 当前班级已被删除或解绑时，自动清空脏指针
            iTeacherProfileService.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<TeacherProfile>()
                    .lambda()
                    .eq(TeacherProfile::getUserId, profile.getUserId())
                    .set(TeacherProfile::getCurrentClassId, null));
        }
        if (classIds.size() == 1) {
            return classIds.get(0);
        }
        if (!classIds.isEmpty()) {
            return classIds.get(0);
        }
        throw new BizException("请先选择班级");
    }

    public TeacherProfile getTeacherProfile() {
        QueryWrapper<TeacherProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherProfile::getUserId, getCurrentUserId()).last("limit 1");
        return iTeacherProfileService.getOne(qw);
    }

    /**
     * require Parent
     */
public void requireParent() {
        requireRole(HostingRoleType.PARENT.getCode());
    }

        /**
     * require Teacher
     */
public void requireTeacher() {
        requireRole(HostingRoleType.TEACHER.getCode());
    }
}
