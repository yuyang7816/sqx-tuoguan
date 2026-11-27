package com.sqx.app.hosting.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.base.enums.AppError;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.base.user.enums.UserStatus;
import com.sqx.app.base.user.enums.UserType;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.referral.user.db.service.IReferralUserCommissionService;
import com.sqx.app.referral.user.domain.entity.ReferralUserCommission;
import com.sqx.app.wallet.wallet.db.service.IUserWalletService;
import com.sqx.app.wallet.wallet.domain.entity.UserWallet;
import com.sqx.app.hosting.utils.HostingPhoneHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import com.sqx.common.core.utils.Md5Utils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 托管账号创建与维护实现。
 */
@Service
public class HostingAccountServiceImpl implements HostingAccountService {

    @Resource
    private IUserService userService;
    @Resource
    private IHostingUserRoleService hostingUserRoleService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private ITeacherCampusService teacherCampusService;
    @Resource
    private IStudentParentRelationService studentParentRelationService;
    @Resource
    private IStudentGuardianService studentGuardianService;
    @Resource
    private IUserWalletService userWalletService;
    @Resource
    private IReferralUserCommissionService referralUserCommissionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeacherProfile createOrUpdateTeacher(String phone, String name, Long institutionId, Long campusId,
                                                List<Long> campusIds, String jobNo, String avatar, Integer status) {
        if (StringUtils.isBlank(phone)) {
            throw new BizException("教师手机号不能为空");
        }
        TeacherProfile existing = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getPhone, phone).last("limit 1"));
        if (existing != null && existing.getUserId() != null) {
            return updateTeacherProfile(existing, name, institutionId, campusId, campusIds, jobNo, avatar, status);
        }
        checkPhoneNotUsedByOtherRole(phone, HostingRoleType.TEACHER.getCode());
        Long userId = createBaseUser(phone, name, avatar);
        ensureHostingRole(userId, HostingRoleType.TEACHER.getCode(), institutionId, campusId, status);
        TeacherProfile profile = new TeacherProfile();
        profile.setUserId(userId);
        profile.setInstitutionId(institutionId);
        profile.setCampusId(campusId);
        profile.setName(HostingPhoneHelper.resolveNickname(name, phone));
        profile.setJobNo(jobNo);
        profile.setAvatar(avatar);
        profile.setPhone(phone);
        profile.setOnlineStatus(1);
        teacherProfileService.save(profile);
        saveTeacherCampus(userId, campusId, campusIds);
        return profile;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long ensureParentAccount(String phone, String name, String relation, String avatar) {
        if (StringUtils.isBlank(phone)) {
            throw new BizException("家长手机号不能为空");
        }
        ParentProfile existing = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getPhone, phone).last("limit 1"));
        if (existing != null) {
            boolean changed = false;
            if (StringUtils.isNotBlank(name) && !StringUtils.equals(name, existing.getName())) {
                existing.setName(name);
                changed = true;
            }
            if (StringUtils.isNotBlank(avatar) && !StringUtils.equals(avatar, existing.getAvatar())) {
                existing.setAvatar(avatar);
                changed = true;
            }
            if (changed) {
                parentProfileService.updateById(existing);
            }
            if (StringUtils.isNotBlank(avatar)) {
                updateUserAvatar(existing.getUserId(), avatar);
            }
            return existing.getUserId();
        }
        checkPhoneNotUsedByOtherRole(phone, HostingRoleType.PARENT.getCode());
        Long userId = createBaseUser(phone, name, avatar);
        // 管理端建档后即可登录家长端，绑孩子/选套餐在登录后完成
        ensureHostingRole(userId, HostingRoleType.PARENT.getCode(), null, null, HostingConstant.STATUS_NORMAL);
        ParentProfile profile = new ParentProfile();
        profile.setUserId(userId);
        profile.setPhone(phone);
        profile.setName(HostingPhoneHelper.resolveNickname(name, phone));
        profile.setAvatar(avatar);
        profile.setPoints(0);
        parentProfileService.save(profile);
        return userId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindStudentParent(Long studentId, Long parentUserId, String relation, boolean primary) {
        StudentParentRelation existing = studentParentRelationService.getOne(new LambdaQueryWrapper<StudentParentRelation>()
                .eq(StudentParentRelation::getStudentId, studentId)
                .eq(StudentParentRelation::getParentUserId, parentUserId)
                .last("limit 1"));
        if (existing == null) {
            StudentParentRelation rel = new StudentParentRelation();
            rel.setStudentId(studentId);
            rel.setParentUserId(parentUserId);
            rel.setRelation(relation);
            rel.setIsPrimary(primary ? 1 : 0);
            studentParentRelationService.save(rel);
        } else if (primary) {
            existing.setIsPrimary(1);
            if (StringUtils.isNotBlank(relation)) {
                existing.setRelation(relation);
            }
            studentParentRelationService.updateById(existing);
        }
        if (primary) {
            studentParentRelationService.list(new LambdaQueryWrapper<StudentParentRelation>()
                            .eq(StudentParentRelation::getStudentId, studentId))
                    .stream()
                    .filter(rel -> !Objects.equals(rel.getParentUserId(), parentUserId))
                    .forEach(rel -> {
                        rel.setIsPrimary(0);
                        studentParentRelationService.updateById(rel);
                    });
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, parentUserId).last("limit 1"));
        if (parent != null) {
            StudentGuardian guardian = studentGuardianService.getOne(new LambdaQueryWrapper<StudentGuardian>()
                    .eq(StudentGuardian::getStudentId, studentId)
                    .eq(StudentGuardian::getPhone, parent.getPhone())
                    .last("limit 1"));
            if (guardian == null) {
                guardian = studentGuardianService.getOne(new LambdaQueryWrapper<StudentGuardian>()
                        .eq(StudentGuardian::getStudentId, studentId)
                        .eq(StudentGuardian::getName, parent.getName())
                        .last("limit 1"));
            }
            if (guardian == null) {
                guardian = new StudentGuardian();
                guardian.setStudentId(studentId);
                guardian.setStatus(HostingConstant.STATUS_NORMAL);
            }
            guardian.setName(parent.getName());
            guardian.setRelation(StringUtils.defaultIfBlank(relation, guardian.getRelation()));
            guardian.setPhone(parent.getPhone());
            guardian.setAvatar(parent.getAvatar());
            if (guardian.getId() == null) {
                studentGuardianService.save(guardian);
            } else {
                studentGuardianService.updateById(guardian);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncStudentPrimaryParent(Long studentId, String phone, String name, String relation, String avatar) {
        if (StringUtils.isBlank(phone)) {
            return;
        }
        String resolvedRelation = StringUtils.defaultIfBlank(relation, "监护人");
        Long parentUserId = ensureParentAccount(phone, name, resolvedRelation, avatar);
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, parentUserId).last("limit 1"));
        if (parent != null) {
            boolean changed = false;
            if (StringUtils.isNotBlank(name) && !StringUtils.equals(name, parent.getName())) {
                parent.setName(name);
                changed = true;
            }
            if (!StringUtils.equals(phone, parent.getPhone())) {
                parent.setPhone(phone);
                changed = true;
            }
            if (StringUtils.isNotBlank(avatar) && !StringUtils.equals(avatar, parent.getAvatar())) {
                parent.setAvatar(avatar);
                changed = true;
            }
            if (changed) {
                parentProfileService.updateById(parent);
            }
        }
        bindStudentParent(studentId, parentUserId, resolvedRelation, true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePrimaryParentAvatar(Long studentId, String avatar) {
        if (StringUtils.isBlank(avatar)) {
            return;
        }
        StudentParentRelation relation = studentParentRelationService.getOne(new LambdaQueryWrapper<StudentParentRelation>()
                .eq(StudentParentRelation::getStudentId, studentId)
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId)
                .last("limit 1"));
        if (relation == null) {
            return;
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, relation.getParentUserId()).last("limit 1"));
        if (parent == null) {
            return;
        }
        parent.setAvatar(avatar);
        parentProfileService.updateById(parent);
        updateUserAvatar(parent.getUserId(), avatar);
        StudentGuardian guardian = studentGuardianService.getOne(new LambdaQueryWrapper<StudentGuardian>()
                .eq(StudentGuardian::getStudentId, studentId)
                .eq(StudentGuardian::getPhone, parent.getPhone())
                .last("limit 1"));
        if (guardian == null) {
            guardian = studentGuardianService.getOne(new LambdaQueryWrapper<StudentGuardian>()
                    .eq(StudentGuardian::getStudentId, studentId)
                    .eq(StudentGuardian::getName, parent.getName())
                    .last("limit 1"));
        }
        if (guardian != null) {
            guardian.setAvatar(avatar);
            studentGuardianService.updateById(guardian);
        }
    }

    @Override
    public void resetPasswordToPhone(String phone) {
        UserEntity user = getUserByPhone(phone);
        if (user == null) {
            throw new BizException(AppError.PHONE_NOT_REGISTER);
        }
        user.setPassword(Md5Utils.md5s(phone));
        userService.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTeacherStatus(Long teacherProfileId, Integer status) {
        TeacherProfile profile = teacherProfileService.getById(teacherProfileId);
        if (profile == null) {
            throw new BizException("教师不存在");
        }
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, profile.getUserId())
                .eq(HostingUserRole::getRoleType, HostingRoleType.TEACHER.getCode())
                .last("limit 1"));
        if (role != null) {
            role.setStatus(status);
            hostingUserRoleService.updateById(role);
        }
        UserEntity user = userService.getById(profile.getUserId());
        if (user != null) {
            user.setStatus(HostingConstant.STATUS_NORMAL.equals(status) ? UserStatus.ENABLE.getCode() : UserStatus.DISABLE.getCode());
            userService.updateById(user);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ParentProfile createParent(String phone, String name) {
        Long userId = ensureParentAccount(phone, name, null, null);
        enableParentLogin(userId);
        return parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, userId).last("limit 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enableParentLogin(Long parentUserId) {
        if (parentUserId == null) {
            throw new BizException("家长用户ID不能为空");
        }
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, parentUserId)
                .eq(HostingUserRole::getRoleType, HostingRoleType.PARENT.getCode())
                .last("limit 1"));
        if (role == null) {
            role = new HostingUserRole();
            role.setUserId(parentUserId);
            role.setRoleType(HostingRoleType.PARENT.getCode());
            role.setStatus(HostingConstant.STATUS_NORMAL);
            hostingUserRoleService.save(role);
        } else {
            role.setStatus(HostingConstant.STATUS_NORMAL);
            hostingUserRoleService.updateById(role);
        }
        UserEntity user = userService.getById(parentUserId);
        if (user != null) {
            user.setStatus(UserStatus.ENABLE.getCode());
            userService.updateById(user);
        }
    }

    private void updateUserAvatar(Long userId, String avatar) {
        if (userId == null || StringUtils.isBlank(avatar)) {
            return;
        }
        UserEntity user = userService.getById(userId);
        if (user != null) {
            user.setAvatar(avatar);
            userService.updateById(user);
        }
    }

    private TeacherProfile updateTeacherProfile(TeacherProfile profile, String name, Long institutionId,
                                                Long campusId, List<Long> campusIds, String jobNo,
                                                String avatar, Integer status) {
        if (StringUtils.isNotBlank(name)) {
            profile.setName(name);
        }
        if (institutionId != null) {
            profile.setInstitutionId(institutionId);
        }
        if (campusId != null) {
            profile.setCampusId(campusId);
        }
        if (StringUtils.isNotBlank(jobNo)) {
            profile.setJobNo(jobNo);
        }
        if (StringUtils.isNotBlank(avatar)) {
            profile.setAvatar(avatar);
        }
        teacherProfileService.updateById(profile);
        if (status != null) {
            updateTeacherStatus(profile.getId(), status);
        }
        saveTeacherCampus(profile.getUserId(), campusId, campusIds);
        return profile;
    }

    private void saveTeacherCampus(Long teacherUserId, Long campusId, List<Long> campusIds) {
        Set<Long> ids = new LinkedHashSet<>();
        if (campusId != null) {
            ids.add(campusId);
        }
        if (CollectionUtils.isNotEmpty(campusIds)) {
            ids.addAll(campusIds);
        }
        if (ids.isEmpty()) {
            return;
        }
        teacherCampusService.remove(new LambdaQueryWrapper<TeacherCampus>()
                .eq(TeacherCampus::getTeacherUserId, teacherUserId));
        List<TeacherCampus> rows = new ArrayList<>();
        for (Long id : ids) {
            TeacherCampus tc = new TeacherCampus();
            tc.setTeacherUserId(teacherUserId);
            tc.setCampusId(id);
            rows.add(tc);
        }
        teacherCampusService.saveBatch(rows);
    }

    private Long createBaseUser(String phone, String name, String avatar) {
        UserEntity user = getUserByPhone(phone);
        if (user != null) {
            if (StringUtils.isNotBlank(avatar)) {
                user.setAvatar(avatar);
                userService.updateById(user);
            }
            return user.getUserId();
        }
        UserEntity userInfo = new UserEntity();
        userInfo.setUserName(HostingPhoneHelper.resolveNickname(name, phone));
        userInfo.setPhone(phone);
        userInfo.setPassword(Md5Utils.md5s(phone));
        userInfo.setStatus(UserStatus.ENABLE.getCode());
        userInfo.setUserType(UserType.USER.getCode());
        userInfo.setIsVip(0);
        userInfo.setInvitationCode(GenUtil.genInviteCode(phone));
        userInfo.setAvatar(avatar);
        userService.save(userInfo);
        registerBiz(userInfo.getUserId());
        return userInfo.getUserId();
    }

    private void ensureHostingRole(Long userId, Integer roleType, Long institutionId, Long campusId, Integer status) {
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, userId)
                .eq(HostingUserRole::getRoleType, roleType)
                .last("limit 1"));
        if (role != null) {
            if (institutionId != null) {
                role.setInstitutionId(institutionId);
            }
            if (campusId != null) {
                role.setCampusId(campusId);
            }
            if (status != null) {
                role.setStatus(status);
            }
            hostingUserRoleService.updateById(role);
            return;
        }
        role = new HostingUserRole();
        role.setUserId(userId);
        role.setRoleType(roleType);
        role.setInstitutionId(institutionId);
        role.setCampusId(campusId);
        role.setStatus(status == null ? HostingConstant.STATUS_NORMAL : status);
        hostingUserRoleService.save(role);
    }

    private void checkPhoneNotUsedByOtherRole(String phone, Integer currentRoleType) {
        UserEntity user = getUserByPhone(phone);
        if (user == null) {
            return;
        }
        List<HostingUserRole> roles = hostingUserRoleService.list(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, user.getUserId()));
        for (HostingUserRole role : roles) {
            if (!Objects.equals(role.getRoleType(), currentRoleType)) {
                throw new BizException(HostingError.PHONE_ALREADY_USED);
            }
        }
        if (HostingRoleType.TEACHER.getCode().equals(currentRoleType)) {
            TeacherProfile other = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getPhone, phone).last("limit 1"));
            if (other != null) {
                throw new BizException(HostingError.PHONE_ALREADY_USED);
            }
        }
    }

    private UserEntity getUserByPhone(String phone) {
        return userService.getOne(new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getPhone, phone).last("limit 1"));
    }

    private void registerBiz(Long userId) {
        UserWallet wallet = new UserWallet();
        wallet.setUserId(userId);
        wallet.setAmount(BigDecimal.ZERO);
        userWalletService.save(wallet);
        ReferralUserCommission commission = new ReferralUserCommission();
        commission.setUserId(userId);
        commission.setCommission(BigDecimal.ZERO);
        referralUserCommissionService.save(commission);
    }
}
