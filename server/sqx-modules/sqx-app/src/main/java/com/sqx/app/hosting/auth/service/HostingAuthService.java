package com.sqx.app.hosting.auth.service;

import com.sqx.app.hosting.auth.domain.bo.HostingAuthLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingPhoneCodeLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingResetPasswordBo;
import com.sqx.app.hosting.auth.domain.vo.HostingLoginVo;
import com.sqx.app.hosting.domain.bo.HostingProfileUpdateBo;



/**
 * Hosting Auth Service 服务接口。
 */
public interface HostingAuthService {

    HostingLoginVo login(HostingAuthLoginBo bo);

    HostingLoginVo phoneCodeLogin(HostingPhoneCodeLoginBo bo);

    /**
     * 微信小程序手机号一键登录（不自动注册家长，须已开通托管角色）。
     */
    HostingLoginVo wxPhoneLogin(com.sqx.app.hosting.auth.domain.bo.HostingWxPhoneLoginBo bo);

    HostingLoginVo me(Integer roleType);

    void resetPassword(HostingResetPasswordBo bo);

    void logout();

    void updateProfile(HostingProfileUpdateBo bo);

    HostingLoginVo refresh(Integer roleType);

    void changePhone(com.sqx.app.hosting.domain.bo.HostingChangePhoneBo bo);

    com.sqx.app.hosting.auth.domain.vo.HostingWechatBindVo bindWechat(String code);
}
