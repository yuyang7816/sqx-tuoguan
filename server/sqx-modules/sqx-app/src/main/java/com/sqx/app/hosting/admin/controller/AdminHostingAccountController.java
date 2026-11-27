package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.bo.AdminResetPasswordBo;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端托管账号维护接口。
 */
@Tag(name = "管理端-托管账号", description = "托管账号密码重置等")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/account")
public class AdminHostingAccountController {

    @Resource
    private HostingAccountService hostingAccountService;

    /**
     * 重置密码为手机号（教师/家长通用）
     */
    @Operation(summary = "重置密码为手机号")
    @PostMapping("resetPassword")
    public Result<Void> resetPassword(@RequestBody @Validated AdminResetPasswordBo bo) {
        hostingAccountService.resetPasswordToPhone(bo.getPhone());
        return Result.success();
    }
}
