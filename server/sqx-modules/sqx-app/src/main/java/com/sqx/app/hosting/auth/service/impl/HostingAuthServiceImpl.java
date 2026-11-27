package com.sqx.app.hosting.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.sqx.app.base.enums.AppError;
import com.sqx.app.base.enums.ClientEnum;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.base.verifyCode.service.VerifyCodeService;
import com.sqx.app.base.constants.SysConfigConstant;
import com.sqx.app.base.utils.SysConfigUtil;
import com.sqx.app.base.utils.wx.WxJsLoginRes;
import com.sqx.app.base.utils.wx.WxUserPhone;
import com.sqx.app.base.utils.wx.WxUtil;
import com.sqx.app.hosting.auth.domain.bo.HostingAuthLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingPhoneCodeLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingResetPasswordBo;
import com.sqx.app.hosting.auth.domain.bo.HostingWxPhoneLoginBo;
import com.sqx.app.hosting.auth.domain.vo.HostingLoginVo;
import com.sqx.app.hosting.auth.domain.vo.HostingWechatBindVo;
import com.sqx.app.hosting.auth.service.HostingAuthService;
import com.sqx.app.hosting.auth.service.HostingLoginEligibilityService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.IHostingUserRoleService;
import com.sqx.app.hosting.db.service.IParentProfileService;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.bo.HostingChangePhoneBo;
import com.sqx.app.hosting.domain.bo.HostingProfileUpdateBo;
import com.sqx.app.hosting.domain.entity.HostingUserRole;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.Md5Utils;
import com.sqx.common.shiro.utils.JwtUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * Hosting Auth Service 服务实现。
 */
@Service
public class HostingAuthServiceImpl implements HostingAuthService {

    @Resource
    private IUserService iUserService;
    @Resource
    private VerifyCodeService verifyCodeService;
    @Resource
    private IHostingUserRoleService iHostingUserRoleService;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private HostingLoginEligibilityService hostingLoginEligibilityService;
    @Resource
    private WxUtil wxUtil;

    @Override
    public HostingLoginVo login(HostingAuthLoginBo bo) {
        hostingLoginEligibilityService.validateLoginEligibility(bo.getPhone(), bo.getRoleType());
        UserEntity user = getUserByPhone(bo.getPhone());
        if ("password".equals(bo.getLoginType())) {
            if (StringUtils.isBlank(bo.getPassword())) {
                throw new BizException("密码不能为空");
            }
            if (Objects.isNull(user)) {
                throw new BizException(AppError.PHONE_NOT_REGISTER);
            }
            if (!Objects.equals(Md5Utils.md5s(bo.getPassword()), user.getPassword())) {
                throw new BizException(AppError.PHONE_OR_PASSWORD_ERROR);
            }
        } else if ("code".equals(bo.getLoginType())) {
            if (StringUtils.isBlank(bo.getVerifyCode())) {
                throw new BizException("验证码不能为空");
            }
            if (!verifyCodeService.verify(bo.getPhone(), bo.getVerifyCode())) {
                throw new BizException(AppError.VERIFY_CODE_ERROR);
            }
            if (Objects.isNull(user)) {
                throw new BizException(AppError.PHONE_NOT_REGISTER);
            }
        } else {
            throw new BizException("不支持的登录方式");
        }

        if (!HostingConstant.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BizException(AppError.ACCOUNT_ABNORMAL);
        }

        HostingUserRole role = getHostingRole(user.getUserId(), bo.getRoleType());
        if (Objects.isNull(role)) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }
        if (!HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }

        return buildLoginVo(user, role);
    }

    @Override
    public HostingLoginVo phoneCodeLogin(HostingPhoneCodeLoginBo bo) {
        hostingLoginEligibilityService.validateLoginEligibility(bo.getPhoneNo(), bo.getRoleType());
        if (!verifyCodeService.verify(bo.getPhoneNo(), bo.getVerifyCode())) {
            throw new BizException(AppError.VERIFY_CODE_ERROR);
        }
        UserEntity user = getUserByPhone(bo.getPhoneNo());
        if (Objects.isNull(user)) {
            throw new BizException(AppError.PHONE_NOT_REGISTER);
        }
        if (!HostingConstant.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BizException(AppError.ACCOUNT_ABNORMAL);
        }
        HostingUserRole role = getHostingRole(user.getUserId(), bo.getRoleType());
        if (Objects.isNull(role) || !HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }
        return buildLoginVo(user, role);
    }

    @Override
    public HostingLoginVo wxPhoneLogin(HostingWxPhoneLoginBo bo) {
        String appId = SysConfigUtil.getConfigValue(SysConfigConstant.Sys.SYS_USER_MA_APPID);
        String secret = SysConfigUtil.getConfigValue(SysConfigConstant.Sys.SYS_USER_MA_SECRET);
        WxJsLoginRes wxJsLoginRes = wxUtil.wxJsLogin(appId, secret, bo.getLoginCode());
        if (StringUtils.isBlank(wxJsLoginRes.getOpenid())) {
            throw new BizException("微信授权失败，未获取到 openId");
        }

        WxUserPhone wxUserPhone = wxUtil.getUserPhoneNumber(
                bo.getPhoneCode(),
                wxJsLoginRes.getOpenid(),
                ClientEnum.USER.getCode()
        );
        String phone = StringUtils.firstNonBlank(wxUserPhone.getPurePhoneNumber(), wxUserPhone.getPhoneNumber());
        if (StringUtils.isBlank(phone)) {
            throw new BizException("未获取到微信手机号");
        }

        hostingLoginEligibilityService.validateLoginEligibility(phone, bo.getRoleType());
        UserEntity user = getUserByPhone(phone);
        if (Objects.isNull(user)) {
            throw new BizException(AppError.PHONE_NOT_REGISTER);
        }
        if (!HostingConstant.STATUS_NORMAL.equals(user.getStatus())) {
            throw new BizException(AppError.ACCOUNT_ABNORMAL);
        }
        HostingUserRole role = getHostingRole(user.getUserId(), bo.getRoleType());
        if (Objects.isNull(role) || !HostingConstant.STATUS_NORMAL.equals(role.getStatus())) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }

        if (!Objects.equals(wxJsLoginRes.getOpenid(), user.getMaOpenId())) {
            user.setMaOpenId(wxJsLoginRes.getOpenid());
            iUserService.updateById(user);
        }
        return buildLoginVo(user, role);
    }

    @Override
    public HostingLoginVo me(Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        UserEntity user = iUserService.getById(userId);
        if (Objects.isNull(user)) {
            throw new BizException(AppError.USER_NOT_FOUND);
        }
        HostingUserRole role = getHostingRole(userId, roleType);
        if (Objects.isNull(role)) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }
        return buildLoginVo(user, role);
    }

    @Override
    public void resetPassword(HostingResetPasswordBo bo) {
        hostingLoginEligibilityService.validateLoginEligibility(bo.getPhone(), bo.getRoleType());
        if (!verifyCodeService.verify(bo.getPhone(), bo.getVerifyCode())) {
            throw new BizException(AppError.VERIFY_CODE_ERROR);
        }
        String newPwd = StringUtils.isNotBlank(bo.getNewPassword()) ? bo.getNewPassword() : bo.getPassword();
        if (StringUtils.isBlank(newPwd) || newPwd.length() < 6) {
            throw new BizException("新密码长度不能少于6位");
        }
        UpdateWrapper<UserEntity> updateWrapper = new UpdateWrapper<>();
        updateWrapper.lambda()
                .eq(UserEntity::getPhone, bo.getPhone())
                .set(UserEntity::getPassword, Md5Utils.md5s(newPwd));
        iUserService.update(new UserEntity(), updateWrapper);
    }

    @Override
    public void logout() {
        // 当前 JWT 无状态，前端清除 token 即可；预留服务端扩展点
    }

    @Override
    public void updateProfile(HostingProfileUpdateBo bo) {
        Long userId = hostingContextHelper.getCurrentUserId();
        hostingContextHelper.requireRole(bo.getRoleType());
        if (HostingRoleType.PARENT.getCode().equals(bo.getRoleType())) {
            ParentProfile profile = getParentProfile(userId);
            if (profile == null) {
                throw new BizException(HostingError.ROLE_NOT_FOUND);
            }
            if (StringUtils.isNotBlank(bo.getName())) {
                profile.setName(bo.getName().trim());
            }
            if (StringUtils.isNotBlank(bo.getAvatar())) {
                profile.setAvatar(bo.getAvatar());
            }
            iParentProfileService.updateById(profile);
        } else if (HostingRoleType.TEACHER.getCode().equals(bo.getRoleType())) {
            TeacherProfile profile = getTeacherProfile(userId);
            if (profile == null) {
                throw new BizException(HostingError.ROLE_NOT_FOUND);
            }
            if (StringUtils.isNotBlank(bo.getName())) {
                profile.setName(bo.getName().trim());
            }
            if (StringUtils.isNotBlank(bo.getAvatar())) {
                profile.setAvatar(bo.getAvatar());
            }
            iTeacherProfileService.updateById(profile);
        }
        UserEntity user = iUserService.getById(userId);
        if (user != null) {
            boolean userChanged = false;
            if (StringUtils.isNotBlank(bo.getName())) {
                user.setUserName(bo.getName().trim());
                userChanged = true;
            }
            if (StringUtils.isNotBlank(bo.getAvatar())) {
                user.setAvatar(bo.getAvatar());
                userChanged = true;
            }
            if (userChanged) {
                iUserService.updateById(user);
            }
        }
    }

    @Override
    public HostingLoginVo refresh(Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        hostingContextHelper.requireRole(roleType);
        UserEntity user = iUserService.getById(userId);
        if (user == null) {
            throw new BizException(AppError.PHONE_NOT_REGISTER);
        }
        HostingUserRole role = getHostingRole(userId, roleType);
        if (role == null) {
            throw new BizException(HostingError.ROLE_NOT_FOUND);
        }
        return buildLoginVo(user, role);
    }

    @Override
    public void changePhone(HostingChangePhoneBo bo) {
        Long userId = hostingContextHelper.getCurrentUserId();
        hostingContextHelper.requireRole(bo.getRoleType());
        if (!verifyCodeService.verify(bo.getPhone(), bo.getVerifyCode())) {
            throw new BizException(AppError.VERIFY_CODE_ERROR);
        }
        UserEntity user = iUserService.getById(userId);
        if (user == null) {
            throw new BizException(AppError.PHONE_NOT_REGISTER);
        }
        user.setPhone(bo.getPhone());
        iUserService.updateById(user);
        if (HostingRoleType.PARENT.getCode().equals(bo.getRoleType())) {
            ParentProfile profile = getParentProfile(userId);
            if (profile != null) {
                profile.setPhone(bo.getPhone());
                iParentProfileService.updateById(profile);
            }
        } else if (HostingRoleType.TEACHER.getCode().equals(bo.getRoleType())) {
            TeacherProfile profile = getTeacherProfile(userId);
            if (profile != null) {
                profile.setPhone(bo.getPhone());
                iTeacherProfileService.updateById(profile);
            }
        }
    }

    @Override
    public HostingWechatBindVo bindWechat(String code) {
        if (StringUtils.isBlank(code)) {
            throw new BizException("code不能为空");
        }
        Long userId = hostingContextHelper.getCurrentUserId();
        UserEntity user = iUserService.getById(userId);
        if (user == null) {
            throw new BizException(AppError.USER_NOT_FOUND);
        }
        String appId = SysConfigUtil.getConfigValue(SysConfigConstant.Sys.SYS_USER_MA_APPID);
        String secret = SysConfigUtil.getConfigValue(SysConfigConstant.Sys.SYS_USER_MA_SECRET);
        WxJsLoginRes wxJsLoginRes = wxUtil.wxJsLogin(appId, secret, code);
        if (StringUtils.isBlank(wxJsLoginRes.getOpenid())) {
            throw new BizException("微信授权失败，未获取到 openId");
        }
        user.setMaOpenId(wxJsLoginRes.getOpenid());
        iUserService.updateById(user);
        HostingWechatBindVo vo = new HostingWechatBindVo();
        vo.setOpenId(wxJsLoginRes.getOpenid());
        return vo;
    }

    private HostingLoginVo buildLoginVo(UserEntity user, HostingUserRole role) {
        HostingLoginVo vo = new HostingLoginVo();
        vo.setToken(jwtUtil.generateToken(user.getUserId()));
        vo.setExpire(jwtUtil.getExpire());
        vo.setUserId(user.getUserId());
        vo.setRoleType(role.getRoleType());
        vo.setPhone(user.getPhone());
        vo.setSchoolId(role.getInstitutionId());
        vo.setOpenId(StringUtils.firstNonBlank(user.getMaOpenId(), user.getMpOpenId()));

        if (HostingRoleType.PARENT.getCode().equals(role.getRoleType())) {
            ParentProfile profile = getParentProfile(user.getUserId());
            if (Objects.nonNull(profile)) {
                vo.setName(profile.getName());
                vo.setAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
            }
        } else if (HostingRoleType.TEACHER.getCode().equals(role.getRoleType())) {
            TeacherProfile profile = getTeacherProfile(user.getUserId());
            if (Objects.nonNull(profile)) {
                vo.setName(profile.getName());
                vo.setAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
                vo.setSchoolId(profile.getInstitutionId());
                vo.setCurrentClassId(profile.getCurrentClassId());
            }
        }
        return vo;
    }

    private UserEntity getUserByPhone(String phone) {
        QueryWrapper<UserEntity> qw = new QueryWrapper<>();
        qw.lambda().eq(UserEntity::getPhone, phone);
        return iUserService.getOne(qw);
    }

    private HostingUserRole getHostingRole(Long userId, Integer roleType) {
        QueryWrapper<HostingUserRole> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingUserRole::getUserId, userId)
                .eq(HostingUserRole::getRoleType, roleType)
                .last("limit 1");
        return iHostingUserRoleService.getOne(qw);
    }

    private ParentProfile getParentProfile(Long userId) {
        QueryWrapper<ParentProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(ParentProfile::getUserId, userId).last("limit 1");
        return iParentProfileService.getOne(qw);
    }

    private TeacherProfile getTeacherProfile(Long userId) {
        QueryWrapper<TeacherProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherProfile::getUserId, userId).last("limit 1");
        return iTeacherProfileService.getOne(qw);
    }
}
