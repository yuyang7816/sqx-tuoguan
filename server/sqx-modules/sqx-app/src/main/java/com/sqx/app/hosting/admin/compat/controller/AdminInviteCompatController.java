package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.admin.compat.utils.QrCodeImageHelper;
import com.sqx.common.core.exception.BizException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Tag(name = "管理端兼容-邀请码", description = "legacy invite API")
@RestController
@RequestMapping("app/invite")
public class AdminInviteCompatController {

    @Resource
    private IUserService userService;

    @Operation(summary = "生成邀请码小程序二维码")
    @GetMapping("mpCreateQr")
    public void mpCreateQr(@RequestParam(required = false) Long userId,
                           @RequestParam(required = false) String invitationCode,
                           @RequestParam(required = false, defaultValue = "320") Integer size,
                           HttpServletResponse response) throws IOException {
        String content = resolveInviteContent(userId, invitationCode);
        byte[] png = QrCodeImageHelper.generatePng(content, size == null || size <= 0 ? 320 : size);
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(png);
        response.flushBuffer();
    }

    private String resolveInviteContent(Long userId, String invitationCode) {
        if (StringUtils.isNotBlank(invitationCode)) {
            return invitationCode.trim();
        }
        if (userId == null) {
            throw new BizException("userId或invitationCode不能为空");
        }
        UserEntity user = userService.getById(userId);
        if (user == null || StringUtils.isBlank(user.getInvitationCode())) {
            throw new BizException("用户邀请码不存在");
        }
        return user.getInvitationCode();
    }
}
