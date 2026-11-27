package com.sqx.app.hosting.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.auth.service.HostingLoginEligibilityService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.HostingUserRole;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.StudentContract;
import com.sqx.app.hosting.domain.entity.StudentParentRelation;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 托管端登录资格校验实现。
 */
@Service
public class HostingLoginEligibilityServiceImpl implements HostingLoginEligibilityService {

    private static final int CONTRACT_ACTIVE = 2;

    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private IHostingUserRoleService hostingUserRoleService;
    @Resource
    private IUserService userService;
    @Resource
    private IStudentParentRelationService studentParentRelationService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private IBillOrderService billOrderService;

    @Override
    public void validateLoginEligibility(String phone, Integer roleType) {
        if (StringUtils.isBlank(phone) || roleType == null) {
            throw new BizException("手机号或角色类型不能为空");
        }
        if (HostingRoleType.TEACHER.getCode().equals(roleType)) {
            validateTeacher(phone);
            return;
        }
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            validateParent(phone);
            return;
        }
        throw new BizException(HostingError.ROLE_NOT_MATCH);
    }

    @Override
    public boolean hasActiveStudent(String phone) {
        ParentProfile profile = getParentByPhone(phone);
        if (profile == null) {
            return false;
        }
        return hasActiveStudentByUserId(profile.getUserId());
    }

    private void validateTeacher(String phone) {
        TeacherProfile profile = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getPhone, phone).last("limit 1"));
        if (profile == null) {
            throw new BizException(HostingError.PHONE_NOT_TEACHER);
        }
        UserEntity user = userService.getById(profile.getUserId());
        if (user == null || !HostingConstant.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BizException(HostingError.PHONE_NOT_TEACHER);
        }
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, profile.getUserId())
                .eq(HostingUserRole::getRoleType, HostingRoleType.TEACHER.getCode())
                .last("limit 1"));
        if (role == null || !HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            throw new BizException(HostingError.PHONE_NOT_TEACHER);
        }
    }

    private void validateParent(String phone) {
        ParentProfile profile = getParentByPhone(phone);
        if (profile == null) {
            throw new BizException(HostingError.PHONE_NOT_PARENT);
        }
        UserEntity user = userService.getById(profile.getUserId());
        if (user == null || !HostingConstant.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BizException(HostingError.PARENT_NOT_ACTIVATED);
        }
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, profile.getUserId())
                .eq(HostingUserRole::getRoleType, HostingRoleType.PARENT.getCode())
                .last("limit 1"));
        if (role == null) {
            throw new BizException(HostingError.PARENT_NOT_ACTIVATED);
        }
        // 历史账号可能仍为禁用：有家长档案即可登录，顺带开通角色
        if (!HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            role.setStatus(HostingConstant.STATUS_NORMAL);
            hostingUserRoleService.updateById(role);
        }
    }

    private boolean hasActiveStudentByUserId(Long parentUserId) {
        List<StudentParentRelation> relations = studentParentRelationService.list(
                new LambdaQueryWrapper<StudentParentRelation>().eq(StudentParentRelation::getParentUserId, parentUserId));
        if (CollectionUtils.isEmpty(relations)) {
            return false;
        }
        List<Long> studentIds = relations.stream()
                .map(StudentParentRelation::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return false;
        }
        long activeStudentCount = studentProfileService.count(new LambdaQueryWrapper<StudentProfile>()
                .in(StudentProfile::getId, studentIds)
                .eq(StudentProfile::getStatus, HostingConstant.STATUS_NORMAL));
        if (activeStudentCount <= 0) {
            return false;
        }
        long paidBillCount = billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                .in(BillOrder::getStudentId, studentIds)
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode()));
        if (paidBillCount > 0) {
            return true;
        }
        LocalDate today = LocalDate.now();
        return studentContractService.count(new LambdaQueryWrapper<StudentContract>()
                .in(StudentContract::getStudentId, studentIds)
                .eq(StudentContract::getStatus, CONTRACT_ACTIVE)
                .isNotNull(StudentContract::getExpireDate)
                .ge(StudentContract::getExpireDate, today)) > 0;
    }

    private ParentProfile getParentByPhone(String phone) {
        return parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getPhone, phone).last("limit 1"));
    }
}
