package com.sqx.app.hosting.auth.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.auth.domain.bo.HostingAuthLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingPhoneCodeLoginBo;
import com.sqx.app.hosting.auth.domain.bo.HostingResetPasswordBo;
import com.sqx.app.hosting.auth.domain.vo.HostingLoginVo;
import com.sqx.app.hosting.auth.service.HostingAuthService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.HostingProfileUpdateBo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 托管端登录鉴权接口，支持家长与教师角色登录。
 */
@Tag(name = "托管-登录", description = "托管登录鉴权")
@RestController
@RequestMapping(HostingConstant.HOSTING_AUTH_PREFIX)
public class HostingAuthController {

    @Resource
    private HostingAuthService hostingAuthService;

    /**
     * 托管用户密码/验证码登录
     */
    @Operation(summary = "登录")
    @PostMapping("login")
    public Result<HostingLoginVo> login(@RequestBody @Validated HostingAuthLoginBo bo) {
        return Result.success(hostingAuthService.login(bo));
    }

    /**
     * 托管用户验证码登录（带 roleType 区分教师/家长端）
     */
    @Operation(summary = "验证码登录")
    @PostMapping("phoneCodeLogin")
    public Result<HostingLoginVo> phoneCodeLogin(@RequestBody @Validated HostingPhoneCodeLoginBo bo) {
        return Result.success(hostingAuthService.phoneCodeLogin(bo));
    }

    /**
     * 微信小程序手机号一键登录（须已开通家长/教师角色）
     */
    @Operation(summary = "微信小程序手机号登录")
    @PostMapping("wxPhoneLogin")
    public Result<HostingLoginVo> wxPhoneLogin(
            @RequestBody @Validated com.sqx.app.hosting.auth.domain.bo.HostingWxPhoneLoginBo bo) {
        return Result.success(hostingAuthService.wxPhoneLogin(bo));
    }

    /**
     * 获取当前登录用户信息
     */
    @Operation(summary = "当前用户")
    @Login
    @GetMapping("me")
    public Result<HostingLoginVo> me(@RequestParam Integer roleType) {
        return Result.success(hostingAuthService.me(roleType));
    }

    /**
     * 重置密码
     */
    @Operation(summary = "重置密码")
    @PostMapping("resetPassword")
    public Result<Void> resetPassword(@RequestBody @Validated HostingResetPasswordBo bo) {
        hostingAuthService.resetPassword(bo);
        return Result.success();
    }

    /**
     * 退出登录
     */
    @Operation(summary = "退出登录")
    @Login
    @PostMapping("logout")
    public Result<Void> logout() {
        hostingAuthService.logout();
        return Result.success();
    }

    /**
     * 更新个人信息（姓名、头像）
     */
    @Operation(summary = "更新个人信息")
    @Login
    @PostMapping("profile/update")
    public Result<Void> updateProfile(@RequestBody @Validated HostingProfileUpdateBo bo) {
        hostingAuthService.updateProfile(bo);
        return Result.success();
    }

    /**
     * 刷新登录 token
     */
    @Operation(summary = "刷新Token")
    @Login
    @PostMapping("refresh")
    public Result<HostingLoginVo> refresh(@RequestParam Integer roleType) {
        return Result.success(hostingAuthService.refresh(roleType));
    }

    /**
     * 更换绑定手机号
     */
    @Operation(summary = "更换手机号")
    @Login
    @PostMapping("changePhone")
    public Result<Void> changePhone(@RequestBody @Validated com.sqx.app.hosting.domain.bo.HostingChangePhoneBo bo) {
        hostingAuthService.changePhone(bo);
        return Result.success();
    }

    /**
     * 绑定微信小程序 openId（支付 JSAPI 所需）
     */
    @Operation(summary = "绑定微信openId")
    @Login
    @PostMapping("bindWechat")
    public Result<com.sqx.app.hosting.auth.domain.vo.HostingWechatBindVo> bindWechat(
            @RequestBody @Validated com.sqx.app.hosting.auth.domain.bo.HostingBindWechatBo bo) {
        return Result.success(hostingAuthService.bindWechat(bo.getCode()));
    }
}
