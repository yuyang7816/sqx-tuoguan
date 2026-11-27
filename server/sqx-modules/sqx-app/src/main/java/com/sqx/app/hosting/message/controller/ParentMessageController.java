package com.sqx.app.hosting.message.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.MessagePageBo;
import com.sqx.app.hosting.domain.vo.HostingMessageVo;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 家长端消息中心接口。
 */
@Tag(name = "托管-家长消息", description = "家长端消息中心")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/message")
public class ParentMessageController {

    @Resource
    private HostingNotificationService hostingNotificationService;

    @Resource
    private HostingContextHelper hostingContextHelper;

    /**
     * 分页查询消息列表
     */
    @Operation(summary = "消息列表")
    @Login
    @PostMapping("list")
    public Result<IPage<HostingMessageVo>> list(@RequestBody @Validated MessagePageBo bo) {
        hostingContextHelper.requireParent();
        return Result.success(hostingNotificationService.page(bo, HostingRoleType.PARENT.getCode()));
    }

    /**
     * 标记单条消息已读
     */
    @Operation(summary = "标记已读")
    @Login
    @PostMapping("read")
    public Result<Void> read(@RequestParam Long messageId) {
        hostingContextHelper.requireParent();
        hostingNotificationService.markRead(messageId, HostingRoleType.PARENT.getCode());
        return Result.success();
    }

    /**
     * 标记全部消息已读
     */
    @Operation(summary = "全部已读")
    @Login
    @PostMapping("readAll")
    public Result<Void> readAll() {
        hostingContextHelper.requireParent();
        hostingNotificationService.markAllRead(HostingRoleType.PARENT.getCode());
        return Result.success();
    }

    /**
     * 查询未读消息数量
     */
    @Operation(summary = "未读数")
    @Login
    @GetMapping("unreadCount")
    public Result<Integer> unreadCount() {
        hostingContextHelper.requireParent();
        return Result.success(hostingNotificationService.unreadCount(HostingRoleType.PARENT.getCode()));
    }
}
